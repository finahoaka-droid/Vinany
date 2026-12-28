package org.example.vinany.services;

import org.example.vinany.dto.SimulationRequest;
import org.example.vinany.dto.SimulationResultat;
import org.example.vinany.dto.SuiviResultat;
import org.example.vinany.models.DonneesFacebookBrute;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.models.EstimationPublication;
import org.example.vinany.models.MesurePublication;
import org.example.vinany.models.PublicationSuivie;
import org.example.vinany.repositories.DonneesFacebookBruteRepository;
import org.example.vinany.repositories.DonneesFacebookEncodedRepository;
import org.example.vinany.repositories.EstimationPublicationRepository;
import org.example.vinany.repositories.ModelesClassificationFacebookRepository;
import org.example.vinany.repositories.PublicationSuivieRepository;
import org.example.vinany.services.FacebookGraphApiService.PremiersCommentaires;
import org.example.vinany.weka.FacebookEncoder;
import org.example.vinany.weka.FacebookInverseOptimizer;
import org.example.vinany.weka.NiveauPage;
import org.example.vinany.weka.PremieresHeures;
import org.example.vinany.weka.TextesProches;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Suit les publications récentes : estimation avec les seules informations d'avant publication, puis à 3 h et
 * à 24 h. Chaque estimation est figée, puis comparée au résultat réel une fois celui-ci collecté.
 */
@Service
public class SuiviService {

    private static final Logger LOG = LoggerFactory.getLogger(SuiviService.class);

    static final List<String> CIBLES = List.of("reactions_classe", "commentaires_classe", "vues_classe");
    static final int JOURS_SUIVIS = 30;
    /** Il faut 30 jours de plus pour compter les publications qui précèdent la plus ancienne. */
    private static final int JOURS_LUS = 2 * JOURS_SUIVIS + 1;
    /** La collecte prend une publication dès son septième jour entamé : son résultat peut alors être connu. */
    static final int JOURS_AVANT_RESULTAT = 6;
    /** Retard admis pour qu'une lecture des réactions et des vues représente encore cet âge. */
    static final Map<Integer, Duration> RETARD_ADMIS = Map.of(3, Duration.ofMinutes(30), 24, Duration.ofHours(2));
    private static final int LONGUEUR_EXTRAIT = 140;

    private final FacebookGraphApiService graphApi;
    private final FacebookConfigService config;
    private final FacebookEncoderService encoder;
    private final SimulationService simulation;
    private final PremieresHeuresService premieresHeures;
    private final CollecteProgressService collecte;
    private final DonneesFacebookEncodedRepository encodedRepo;
    private final DonneesFacebookBruteRepository bruteRepo;
    private final ModelesClassificationFacebookRepository modeleRepo;
    private final PublicationSuivieRepository publicationRepo;
    private final EstimationPublicationRepository estimationRepo;
    private final boolean actif;

    private final AtomicBoolean enCours = new AtomicBoolean();
    private volatile LocalDateTime dernierReleve;
    private volatile String avertissement;
    private volatile boolean historiqueLu;

    public SuiviService(FacebookGraphApiService graphApi, FacebookConfigService config,
                        FacebookEncoderService encoder, SimulationService simulation,
                        PremieresHeuresService premieresHeures, CollecteProgressService collecte,
                        DonneesFacebookEncodedRepository encodedRepo, DonneesFacebookBruteRepository bruteRepo,
                        ModelesClassificationFacebookRepository modeleRepo,
                        PublicationSuivieRepository publicationRepo, EstimationPublicationRepository estimationRepo,
                        @Value("${app.suivi.actif:true}") boolean actif) {
        this.graphApi = graphApi;
        this.config = config;
        this.encoder = encoder;
        this.simulation = simulation;
        this.premieresHeures = premieresHeures;
        this.collecte = collecte;
        this.encodedRepo = encodedRepo;
        this.bruteRepo = bruteRepo;
        this.modeleRepo = modeleRepo;
        this.publicationRepo = publicationRepo;
        this.estimationRepo = estimationRepo;
        this.actif = actif;
    }

    @Scheduled(initialDelayString = "${app.suivi.delai-initial-ms:60000}",
            fixedDelayString = "${app.suivi.intervalle-ms:900000}")
    void releverAutomatiquement() {
        if (actif && config.estConfiguree()) lancerReleve();
    }

    /** Démarre un relevé en tâche de fond. Sans effet si un relevé ou une collecte est déjà en cours. */
    public void lancerReleve() {
        if (collecte.getProgression().isEnCours() || !enCours.compareAndSet(false, true)) return;
        CompletableFuture.runAsync(() -> {
            try {
                avertissement = relever(LocalDateTime.now(ZoneOffset.UTC));
            } catch (Exception e) {
                LOG.error("Relevé du suivi interrompu", e);
                avertissement = "Le relevé n'a pas pu aller au bout. Réessayer dans quelques minutes.";
            } finally {
                dernierReleve = LocalDateTime.now(ZoneOffset.UTC);
                enCours.set(false);
            }
        });
    }

    private record Echeance(String cible, int moment) {
    }

    /** @return avertissement à afficher, ou {@code null} */
    private String relever(LocalDateTime maintenant) throws Exception {
        String jusqua = maintenant.toLocalDate().plusDays(1).toString();
        List<DonneesFacebookEncoded> historique = encodedRepo.findAllChronologique();

        FacebookGraphApiService.PremiersCommentairesResult lus = graphApi.getPremiersCommentaires(
                debutLecture(historique, maintenant), jusqua, 24);
        premieresHeures.enregistrer(lus.publications(), maintenant);
        if (lus.erreur() != null) return "Facebook n'a pas renvoyé tous les commentaires : " + lus.erreur();
        historiqueLu = true;

        LocalDateTime debut = maintenant.minusDays(JOURS_SUIVIS);
        Map<String, PremiersCommentaires> recentes = new LinkedHashMap<>();
        for (PremiersCommentaires p : lus.publications()) {
            if (!p.publication().isBefore(debut)) recentes.put(p.fbPostId(), p);
        }
        Map<String, List<Echeance>> aEstimer = echeances(recentes, maintenant);
        Map<String, List<MesurePublication>> aRelever = mesuresDuMoment(recentes, maintenant);
        Set<String> aLire = new HashSet<>(aEstimer.keySet());
        aLire.addAll(aRelever.keySet());
        if (aLire.isEmpty()) return null;

        FacebookGraphApiService.PostsResult posts = graphApi.getPosts(
                maintenant.toLocalDate().minusDays(JOURS_LUS).toString(), jusqua);
        if (!posts.isOk()) return "Facebook n'a pas renvoyé les publications : " + posts.erreur;
        List<String> ignorees = new ArrayList<>();
        List<DonneesFacebookBrute> brutes = encoder.buildBruteEntities(posts.posts, null, ignorees, 0, aLire::contains);

        for (DonneesFacebookBrute b : brutes) {
            for (MesurePublication m : aRelever.getOrDefault(b.getFbPostId(), List.of())) {
                premieresHeures.completer(m, b.getReactions(), b.getVues());
            }
        }
        if (!aEstimer.isEmpty()) estimer(brutes, recentes, aEstimer, historique, maintenant);
        return ignorees.isEmpty() ? null : ignorees.size() + " publication(s) sans estimation : mesures illisibles.";
    }

    /**
     * Au premier relevé après un démarrage, remonte jusqu'à la plus ancienne publication collectée sans mesure :
     * les dates de ses commentaires servent à entraîner les modèles à 3 h et 24 h.
     */
    private String debutLecture(List<DonneesFacebookEncoded> historique, LocalDateTime maintenant) {
        LocalDateTime limite = maintenant.minusDays(JOURS_SUIVIS + 1L);
        LocalDateTime debut = limite;
        if (!historiqueLu) {
            Set<String> mesurees = premieresHeures.commentairesParPublication().keySet();
            debut = historique.stream()
                    .filter(e -> e.getDatePublication() != null && e.getFbPostId() != null
                            && !mesurees.contains(e.getFbPostId()))
                    .map(DonneesFacebookEncoded::getDatePublication)
                    .min(Comparator.naturalOrder()).filter(limite::isAfter).orElse(limite);
        }
        return debut.toLocalDate().toString();
    }

    /**
     * Moments estimables par cible. Un modèle de suivi plus ancien que le modèle d'avant publication vient d'un
     * entraînement précédent : le dernier ne l'a pas retenu, on ne l'utilise plus.
     */
    private Map<String, List<Integer>> momentsDisponibles() {
        List<Object[]> derniers = modeleRepo.findDerniersParMoment();
        Map<String, Integer> reference = new HashMap<>();
        for (Object[] m : derniers) {
            if ((Integer) m[1] == PremieresHeures.AVANT_PUBLICATION) reference.put((String) m[0], (Integer) m[2]);
        }
        Map<String, List<Integer>> moments = new LinkedHashMap<>();
        for (String cible : CIBLES) {
            if (!reference.containsKey(cible)) continue;
            moments.put(cible, derniers.stream()
                    .filter(m -> cible.equals(m[0]) && (Integer) m[2] >= reference.get(cible))
                    .map(m -> (Integer) m[1]).sorted().toList());
        }
        return moments;
    }

    /** Estimations dont l'heure est passée, avec un modèle disponible, et pas encore faites. */
    private Map<String, List<Echeance>> echeances(Map<String, PremiersCommentaires> recentes, LocalDateTime maintenant) {
        Set<String> faites = new HashSet<>();
        for (EstimationPublication e : estimationRepo.findByFbPostIdStartingWith(prefixePage())) {
            faites.add(e.getFbPostId() + "|" + e.getVariableCible() + "|" + e.getMomentHeures());
        }
        Map<String, List<Integer>> moments = momentsDisponibles();
        Map<String, List<Echeance>> dues = new HashMap<>();
        for (PremiersCommentaires p : recentes.values()) {
            moments.forEach((cible, disponibles) -> {
                for (int moment : disponibles) {
                    if (p.publication().plusHours(moment).isAfter(maintenant)) continue;
                    if (faites.contains(p.fbPostId() + "|" + cible + "|" + moment)) continue;
                    dues.computeIfAbsent(p.fbPostId(), k -> new ArrayList<>()).add(new Echeance(cible, moment));
                }
            });
        }
        return dues;
    }

    /** Mesures dont l'âge vient d'être atteint : seules celles-là peuvent encore recevoir réactions et vues. */
    private Map<String, List<MesurePublication>> mesuresDuMoment(Map<String, PremiersCommentaires> recentes,
                                                                 LocalDateTime maintenant) {
        Map<String, List<MesurePublication>> mesures = new HashMap<>();
        for (MesurePublication m : premieresHeures.lire(recentes.keySet())) {
            if (m.getReactions() == null
                    && aTemps(recentes.get(m.getFbPostId()).publication(), m.getAgeHeures(), maintenant)) {
                mesures.computeIfAbsent(m.getFbPostId(), k -> new ArrayList<>()).add(m);
            }
        }
        return mesures;
    }

    static boolean aTemps(LocalDateTime publication, int age, LocalDateTime maintenant) {
        LocalDateTime echeance = publication.plusHours(age);
        return !maintenant.isBefore(echeance)
                && !maintenant.isAfter(echeance.plus(RETARD_ADMIS.getOrDefault(age, Duration.ZERO)));
    }

    private void estimer(List<DonneesFacebookBrute> brutes, Map<String, PremiersCommentaires> recentes,
                         Map<String, List<Echeance>> aEstimer, List<DonneesFacebookEncoded> historique,
                         LocalDateTime maintenant) throws Exception {
        NiveauPage niveaux = new NiveauPage(historique);
        TextesProches proches = new TextesProches(historique, bruteRepo.textesParPublication(), niveaux);
        PremieresHeures premieres = new PremieresHeures(historique, premieresHeures.commentairesParPublication());
        Map<Echeance, SimulationService.ModeleEnregistre> modeles = new HashMap<>();

        for (DonneesFacebookBrute b : brutes) {
            LocalDateTime date = b.getDatePublication();
            NiveauPage.Instantane niveau = niveaux.a(date);
            Map<String, String> brut = demande(b).toRawMap();
            brut.putAll(proches.variables(date, b.getMessage()));

            List<EstimationPublication> nouvelles = new ArrayList<>();
            for (Echeance e : aEstimer.getOrDefault(b.getFbPostId(), List.of())) {
                if (Double.isNaN(niveau.reference(e.cible()))) continue; // pas de tranches sans niveau connu
                if (!modeles.containsKey(e)) modeles.put(e, simulation.chargerModele(e.cible(), e.moment()));
                SimulationService.ModeleEnregistre modele = modeles.get(e);
                if (modele == null || modele.lot().rapport == null || modele.lot().rapport.bornes == null) continue;

                Map<String, String> variables = new LinkedHashMap<>(brut);
                if (e.moment() != PremieresHeures.AVANT_PUBLICATION) {
                    int recus = recentes.get(b.getFbPostId()).avant(e.moment());
                    premieres.a(date, e.moment(), recus)
                            .forEach((k, v) -> variables.put(k, v.isNaN() ? "" : String.valueOf(v)));
                }
                SimulationResultat.PredictionDetail detail = simulation.predire(e.cible(), modele.lot(),
                        FacebookInverseOptimizer.encoder(variables, niveau), niveau);
                long[] bornes = modele.lot().rapport.bornes.bornes(niveau.reference(e.cible()));
                nouvelles.add(figer(b.getFbPostId(), e, detail, bornes, modele.id(), maintenant));
            }
            if (nouvelles.isEmpty()) continue;
            if (!publicationRepo.existsById(b.getFbPostId())) publicationRepo.save(suivie(b, maintenant));
            estimationRepo.saveAll(nouvelles);
        }
    }

    private static EstimationPublication figer(String fbPostId, Echeance echeance,
                                               SimulationResultat.PredictionDetail detail, long[] bornes,
                                               Integer modeleId, LocalDateTime maintenant) {
        EstimationPublication e = new EstimationPublication();
        e.setFbPostId(fbPostId);
        e.setMomentHeures(echeance.moment());
        e.setVariableCible(echeance.cible());
        e.setClasse(detail.getClassePredite());
        e.setTranche(detail.getReperes() == null ? null : detail.getReperes().get(detail.getClassePredite()));
        e.setProbabilite(detail.getProbabilite());
        e.setFiabilite(detail.getFiabilite());
        e.setSeuilBas(bornes[0]);
        e.setSeuilHaut(bornes.length > 1 ? bornes[1] : null);
        e.setModeleId(modeleId);
        e.setDateEstimation(maintenant);
        return e;
    }

    private static PublicationSuivie suivie(DonneesFacebookBrute b, LocalDateTime maintenant) {
        PublicationSuivie p = new PublicationSuivie();
        p.setFbPostId(b.getFbPostId());
        p.setDatePublication(b.getDatePublication());
        p.setTypePost(b.getTypePost());
        p.setMessage(b.getMessage());
        p.setDateAjout(maintenant);
        return p;
    }

    /** La publication décrite comme un brouillon : même encodage que la prédiction. */
    static SimulationRequest demande(DonneesFacebookBrute b) {
        SimulationRequest r = new SimulationRequest();
        r.setTypePost(b.getTypePost());
        r.setLongueurMessage(b.getLongueurMessage());
        r.setNbHashtags(b.getNbHashtags());
        r.setNbTags(b.getNbTags());
        r.setContientLienExterne(b.getContientLienExterne());
        r.setContientEmoji(b.getContientEmoji());
        r.setContientQuestion(b.getContientQuestion());
        r.setRatioImage(b.getRatioImage());
        r.setNbPhotosAlbum(b.getNbPhotosAlbum());
        r.setDureeVideo(b.getDureeVideo());
        r.setLongueurTitreVideo(b.getLongueurTitreVideo());
        r.setJourSemaine(b.getJourSemaine());
        r.setHeurePublication(b.getHeurePublication());
        r.setJoursDepuisDernierPost(b.getJoursDepuisDernierPost());
        r.setNbPosts7j(b.getNbPosts7j());
        r.setNbPosts30j(b.getNbPosts30j());
        r.setMessage(b.getMessage());
        r.setReel(b.getReel());
        r.setSponsorisee(b.getVuesSponsorisees() != null && b.getVuesSponsorisees() > 0);
        return r;
    }

    private String prefixePage() {
        return config.getPageId() + "_";
    }

    /** Publications des 30 derniers jours et bilan de toutes les estimations déjà vérifiables. */
    public SuiviResultat lire() {
        List<PublicationSuivie> publications =
                publicationRepo.findByFbPostIdStartingWithOrderByDatePublicationDesc(prefixePage());
        Map<String, List<EstimationPublication>> estimations = new HashMap<>();
        for (EstimationPublication e : estimationRepo.findByFbPostIdStartingWith(prefixePage())) {
            estimations.computeIfAbsent(e.getFbPostId(), k -> new ArrayList<>()).add(e);
        }
        Map<String, DonneesFacebookEncoded> reels = new HashMap<>();
        for (DonneesFacebookEncoded e : encodedRepo.findByFbPostIdIn(
                publications.stream().map(PublicationSuivie::getFbPostId).toList())) {
            reels.put(e.getFbPostId(), e);
        }

        LocalDateTime debut = LocalDateTime.now(ZoneOffset.UTC).minusDays(JOURS_SUIVIS);
        List<SuiviResultat.Publication> recentes = new ArrayList<>();
        Map<String, Map<Integer, int[]>> comptes = new LinkedHashMap<>();
        for (String cible : CIBLES) comptes.put(cible, new TreeMap<>());
        for (PublicationSuivie p : publications) {
            List<SuiviResultat.Cible> cibles = new ArrayList<>();
            for (String cible : CIBLES) {
                SuiviResultat.Cible detail = detail(p, cible,
                        estimations.getOrDefault(p.getFbPostId(), List.of()), reels.get(p.getFbPostId()));
                if (detail.estimations().isEmpty()) continue;
                cibles.add(detail);
                for (SuiviResultat.Estimation e : detail.estimations()) {
                    if (e.juste() == null || e.tardive()) continue;
                    int[] compte = comptes.get(cible).computeIfAbsent(e.momentHeures(), k -> new int[2]);
                    compte[0]++;
                    if (e.juste()) compte[1]++;
                }
            }
            if (!p.getDatePublication().isBefore(debut)) {
                recentes.add(new SuiviResultat.Publication(p.getFbPostId(), p.getDatePublication(), p.getTypePost(),
                        extrait(p.getMessage()), cibles));
            }
        }
        List<SuiviResultat.Bilan> bilan = new ArrayList<>();
        comptes.forEach((cible, parMoment) -> parMoment.forEach((moment, c) ->
                bilan.add(new SuiviResultat.Bilan(cible, moment, c[0], c[1]))));
        return new SuiviResultat(enCours.get(), dernierReleve, avertissement, momentsDisponibles(),
                bilan, recentes);
    }

    static SuiviResultat.Cible detail(PublicationSuivie p, String cible, List<EstimationPublication> toutes,
                                      DonneesFacebookEncoded reel) {
        List<EstimationPublication> estimations = toutes.stream().filter(e -> cible.equals(e.getVariableCible()))
                .sorted(Comparator.comparing(EstimationPublication::getMomentHeures)).toList();
        Double valeur = reel == null ? null : NiveauPage.mesure(reel, cible.replace("_classe", ""));
        List<SuiviResultat.Estimation> sorties = estimations.stream().map(e -> new SuiviResultat.Estimation(
                e.getMomentHeures(), e.getClasse(), e.getTranche(), e.getProbabilite(), e.getFiabilite(),
                e.getDateEstimation().isAfter(p.getDatePublication().plusDays(JOURS_AVANT_RESULTAT)),
                valeur == null ? null : e.getClasse().equals(classeReelle(valeur, e)))).toList();
        return new SuiviResultat.Cible(cible, sorties, valeur, valeur == null || estimations.isEmpty() ? null
                : classeReelle(valeur, estimations.get(estimations.size() - 1)));
    }

    /** Classe du résultat avec les bornes figées au moment de l'estimation. */
    static String classeReelle(double valeur, EstimationPublication e) {
        if (valeur <= e.getSeuilBas()) return FacebookEncoder.FAIBLE;
        if (e.getSeuilHaut() == null || valeur > e.getSeuilHaut()) return FacebookEncoder.ELEVE;
        return FacebookEncoder.MOYEN;
    }

    private static String extrait(String message) {
        if (message == null || message.isBlank()) return null;
        String ligne = message.strip().replaceAll("\\s+", " ");
        return ligne.codePointCount(0, ligne.length()) <= LONGUEUR_EXTRAIT ? ligne
                : ligne.substring(0, ligne.offsetByCodePoints(0, LONGUEUR_EXTRAIT)).strip() + "…";
    }
}
