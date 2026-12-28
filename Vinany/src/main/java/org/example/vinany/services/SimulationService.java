package org.example.vinany.services;

import org.example.vinany.dto.SimulationRequest;
import org.example.vinany.dto.SimulationResultat;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.repositories.DonneesFacebookBruteRepository;
import org.example.vinany.repositories.DonneesFacebookEncodedRepository;
import org.example.vinany.weka.FacebookInverseOptimizer;
import org.example.vinany.weka.ModelQuality;
import org.example.vinany.weka.NiveauPage;
import org.example.vinany.weka.PremieresHeures;
import org.example.vinany.weka.TextesProches;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import weka.core.Instance;
import weka.core.Instances;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service pour la simulation de publications Facebook et la prédiction
 * du nombre de réactions, de commentaires et de vues.
 */
@Service
public class SimulationService {

    @Value("${app.prediction.db-url:jdbc:postgresql://localhost:5433/facebook}")
    private String dbUrl;

    @Value("${app.prediction.db-user:postgres}")
    private String dbUser;

    @Value("${app.prediction.db-password:}")
    private String dbPassword;

    private final DonneesFacebookEncodedRepository encodedRepo;

    private final DonneesFacebookBruteRepository bruteRepo;

    public SimulationService(DonneesFacebookEncodedRepository encodedRepo,
                              DonneesFacebookBruteRepository bruteRepo) {
        this.encodedRepo = encodedRepo;
        this.bruteRepo = bruteRepo;
    }

    public SimulationResultat simuler(SimulationRequest request) {
        SimulationResultat resultat = new SimulationResultat();

        if (request == null) {
            request = new SimulationRequest();
        }

        Map<String, String> raw = request.toRawMap();
        String typePost = raw.getOrDefault("type_post", "photo");

        try (Connection conn = connexion()) {

            // Le brouillon est placé au niveau récent de la page, comme les publications d'apprentissage.
            LocalDateTime maintenant = LocalDateTime.now(ZoneOffset.UTC);
            List<DonneesFacebookEncoded> publications = encodedRepo.findAllChronologique();
            NiveauPage historique = new NiveauPage(publications);
            NiveauPage.Instantane niveau = historique.a(maintenant);
            raw.putAll(new TextesProches(publications, bruteRepo.textesParPublication(), historique)
                    .variables(maintenant, request.getMessage()));
            Map<String, String> encode = FacebookInverseOptimizer.encoder(raw, niveau);
            resultat.setAvertissementNiveau(niveau.avertissement());

            // 1. Charger et prédire les réactions
            ModelQuality.Lot lotReactions = chargerDernierModele(conn, "reactions_classe");
            if (lotReactions == null) {
                resultat.setErreur("Aucun modèle trouvé pour 'reactions_classe'. Veuillez d'abord exécuter l'entraînement (POST /entrainement/lancer).");
                resultat.setMessage("Échec de la simulation : modèle manquant.");
                return resultat;
            }
            resultat.setReactions(predire("reactions_classe", lotReactions, encode, niveau));

            // 2. Charger et prédire les commentaires
            ModelQuality.Lot lotCommentaires = chargerDernierModele(conn, "commentaires_classe");
            if (lotCommentaires == null) {
                resultat.setErreur("Aucun modèle trouvé pour 'commentaires_classe'. Veuillez d'abord exécuter l'entraînement (POST /entrainement/lancer).");
                resultat.setMessage("Échec de la simulation : modèle manquant.");
                return resultat;
            }
            resultat.setCommentaires(predire("commentaires_classe", lotCommentaires, encode, niveau));

            // 3. Charger et prédire les vues (post_media_view existe pour tous les types de posts)
            SimulationResultat.PredictionDetail detailVues = new SimulationResultat.PredictionDetail();
            detailVues.setCible("vues_classe");
            detailVues.setApplicable(true);

            ModelQuality.Lot lotVues = chargerDernierModele(conn, "vues_classe");
            if (lotVues != null) {
                detailVues = predire("vues_classe", lotVues, encode, niveau);
                detailVues.setApplicable(true);
            } else {
                detailVues.setClassePredite("inconnue");
                detailVues.setAvertissement("Modèle des vues non encore entraîné.");
            }
            resultat.setVues(detailVues);

            resultat.setMessage("Simulation calculée avec succès pour une publication de type '" + typePost + "'.");

        } catch (Exception e) {
            resultat.setErreur("Erreur lors de la simulation : " + e.getMessage());
            resultat.setMessage("Échec de la simulation.");
        }

        return resultat;
    }

    SimulationResultat.PredictionDetail predire(
            String cible, ModelQuality.Lot lot, Map<String, String> encode,
            NiveauPage.Instantane niveau) throws Exception {

        SimulationResultat.PredictionDetail detail = new SimulationResultat.PredictionDetail();
        detail.setCible(cible);
        detail.setApplicable(true);

        if (lot == null || lot.modele == null || lot.entete == null) {
            detail.setClassePredite("inconnue");
            detail.setAvertissement("Modèle ou entête indisponible pour " + cible);
            return detail;
        }

        Instances entete = lot.entete;
        Instance inst = FacebookInverseOptimizer.instanceFrom(entete, encode);

        double[] dist = lot.modele.distributionForInstance(inst);
        int best = 0;
        for (int i = 1; i < dist.length; i++) {
            if (dist[i] > dist[best]) best = i;
        }

        String classe = entete.classAttribute().value(best);
        double proba = dist[best] * 100;

        detail.setClassePredite(classe);
        detail.setProbabilite(Math.round(proba * 10.0) / 10.0);

        ModelQuality.Rapport rapport = lot.rapport;
        if (rapport != null) {
            detail.setFiabilite(rapport.verdict);
            if (rapport.fiable()) {
                detail.setAvertissement("");
            } else if (ModelQuality.INSUFFISANT.equals(rapport.verdict)) {
                detail.setAvertissement("[!] Données insuffisantes à l'entraînement : résultat purement indicatif.");
            } else if (ModelQuality.A_CONFIRMER.equals(rapport.verdict)) {
                detail.setAvertissement("Modèle meilleur qu'une règle simple sur le passé, mais encore trop peu de "
                        + "publications récentes pour le confirmer.");
            } else {
                detail.setAvertissement("[!] Modèle pas assez meilleur qu'une règle simple : résultat purement indicatif.");
            }
            if (rapport.seuilConfiance != null) {
                boolean elevee = dist[best] >= rapport.seuilConfiance;
                detail.setConfiance(elevee ? SimulationResultat.CONFIANCE_ELEVEE : SimulationResultat.CONFIANCE_MODEREE);
                detail.setTauxReussite(Math.round(
                        (elevee ? rapport.accuracyConfiante : rapport.accuracyModeree) * 1000.0) / 10.0);
            }
        } else {
            detail.setFiabilite("INCONNUE");
            detail.setAvertissement("(fiabilité inconnue : réentraîner)");
        }

        Map<String, Double> distMap = new LinkedHashMap<>();
        for (int i = 0; i < dist.length; i++) {
            String c = entete.classAttribute().value(i);
            if (!c.equals("non_applicable")) {
                distMap.put(c, Math.round(dist[i] * 1000.0) / 10.0);
            }
        }
        detail.setProbabilitesParClasse(distMap);
        detail.setReperes(reperes(rapport, niveau));

        return detail;
    }

    /** Tranche de chaque classe au niveau actuel de la page (ex. « 0 à 16 réactions »). */
    private Map<String, String> reperes(ModelQuality.Rapport rapport, NiveauPage.Instantane niveau) {
        if (rapport == null) return null;
        Map<String, String> descriptions = rapport.descriptions(niveau.reference(rapport.cible));
        return descriptions.isEmpty() ? null : descriptions;
    }

    /** Modèle relu, avec son identifiant en base. */
    record ModeleEnregistre(int id, ModelQuality.Lot lot) {
    }

    private Connection connexion() throws SQLException {
        return DriverManager.getConnection(dbUrl, dbUser, dbPassword);
    }

    private ModelQuality.Lot chargerDernierModele(Connection conn, String cible) throws Exception {
        ModeleEnregistre modele = chargerDernierModele(conn, cible, PremieresHeures.AVANT_PUBLICATION);
        return modele == null ? null : modele.lot();
    }

    /** Dernier modèle entraîné pour cette cible à ce moment, ou {@code null}. */
    ModeleEnregistre chargerModele(String cible, int moment) throws Exception {
        try (Connection conn = connexion()) {
            return chargerDernierModele(conn, cible, moment);
        }
    }

    private ModeleEnregistre chargerDernierModele(Connection conn, String cible, int moment) throws Exception {
        String sql = """
                SELECT id, modele_binaire FROM modeles_classification_facebook
                WHERE variable_cible = ? AND moment_heures = ?
                ORDER BY date_entrainement DESC, id DESC
                LIMIT 1
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, cible);
            stmt.setInt(2, moment);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) return null;
                byte[] bytes = rs.getBytes("modele_binaire");
                if (bytes == null || bytes.length == 0) return null;
                return new ModeleEnregistre(rs.getInt("id"), ModelQuality.deserialiser(bytes));
            }
        }
    }
}
