package org.example.vinany.weka;

import weka.classifiers.Classifier;
import weka.classifiers.trees.J48;
import weka.classifiers.trees.RandomForest;
import weka.core.Attribute;
import weka.core.Instance;
import weka.core.Instances;
import weka.filters.Filter;
import weka.filters.unsupervised.attribute.Remove;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Évaluation honnête et choix du modèle.
 *
 * <ul>
 *   <li><b>validation dans le temps</b> (celle qui donne le verdict) : le modèle apprend sur les
 *       posts les plus anciens et prédit le bloc suivant, puis on recommence en avançant ; c'est
 *       la situation réelle d'usage (prédire un post futur) ;</li>
 *   <li>une validation croisée aléatoire est conservée à titre indicatif : elle est optimiste dès
 *       que les performances de la page changent avec le temps ;</li>
 *   <li>référence à battre : la meilleure de « la classe majoritaire de l'apprentissage » et
 *       « la classe majoritaire des posts les plus récents de l'apprentissage » ;</li>
 *   <li>seuils des classes (médiane pour les réactions, médiane des posts commentés pour les commentaires,
 *       33 % / 66 % pour les vues) recalculés à chaque étape sur l'apprentissage seul,
 *       pour qu'aucune information du test ne serve à définir les classes ;</li>
 *   <li>variables de position dans le temps ({@link #ATTRIBUTS_EXCLUS}) retirées des modèles : un compteur
 *       qui croît à chaque post ne se généralise pas à un post futur et laisse le modèle lire l'époque ;</li>
 *   <li>verdict explicite : FIABLE, NON_FIABLE ou INSUFFISANT, selon les règles de {@link VerdictFiabilite}
 *       (marge à 95 % et constance bloc par bloc).</li>
 * </ul>
 *
 * Les lignes doivent arriver en ordre chronologique (le CSV d'entraînement est trié ainsi).
 */
public class ModelQuality {

    static final int FOLDS = 5;
    static final int REPEATS = 10;
    static final long SEED = 42;
    /** En dessous, aucune estimation n'est assez stable pour parler de fiabilité. */
    static final int MIN_INSTANCES = 60;
    /** Gain minimal, après marge d'erreur, sur la meilleure référence. */
    static final double MIN_LIFT = VerdictFiabilite.MIN_LIFT;

    /** Part des posts (les plus anciens) toujours utilisée pour apprendre avant le premier test. */
    static final double PART_APPRENTISSAGE_INITIALE = 0.5;
    /** Nombre de blocs de test successifs dans la validation dans le temps. */
    static final int BLOCS = 5;
    /** Taille de la fenêtre « posts récents » de la référence de persistance. */
    static final int FENETRE_RECENTE = 15;

    /** Variable de contexte temporel : position chronologique du post (1 = le plus ancien). */
    public static final String ATTR_RANG = "rang_post";
    private static final String PREFIXE_RANG = "rang_suivant=";

    /** Variables qui situent un post dans le temps : exclues des modèles (le CSV les garde pour l'ordre). */
    static final List<String> ATTRIBUTS_EXCLUS = List.of(ATTR_RANG);

    static final String COL_NUM = "__num";
    public static final String FIABLE = "FIABLE";
    public static final String NON_FIABLE = "NON_FIABLE";
    public static final String INSUFFISANT = "INSUFFISANT";

    /** Modèle candidat : arbre contraint (probabilités lissées) ou forêt aléatoire. */
    static class Candidat {
        final String nom;
        final Supplier<Classifier> usine;

        Candidat(String nom, Supplier<Classifier> usine) {
            this.nom = nom;
            this.usine = usine;
        }
    }

    static final List<Candidat> CANDIDATS = List.of(
            new Candidat("J48 contraint", () -> {
                J48 arbre = new J48();
                arbre.setMinNumObj(10);
                arbre.setConfidenceFactor(0.1f);
                arbre.setUseLaplace(true);
                return arbre;
            }),
            new Candidat("Random Forest", () -> {
                RandomForest foret = new RandomForest();
                foret.setNumIterations(100);
                foret.setSeed(1);
                foret.setNumExecutionSlots(1);
                return foret;
            }));

    /** Résultat d'évaluation conservé avec le modèle. */
    public static class Rapport implements Serializable {
        private static final long serialVersionUID = 1L;
        public String cible;
        public String modele;
        public String verdict;
        public int n;
        public double accuracy;          // validation croisée, 0..1
        public double baseline;          // classe majoritaire
        public double ecartType;         // entre répétitions
        public double erreurStandard;    // binomiale, sqrt(p(1-p)/n)
        public double brier;             // plus bas = mieux
        public double brierBaseline;
        /** Dernier bloc de test (le plus récent). */
        public double temporel = Double.NaN;
        public double temporelBaseline = Double.NaN;
        /** Validation croisée aléatoire : indicative, optimiste quand la page évolue. */
        public double accuracyAleatoire = Double.NaN;
        public double baselineMajoritaire = Double.NaN;
        public double baselineRecente = Double.NaN;
        public int nbTests;
        public int nbBlocs;
        /** Blocs de test où la meilleure règle naïve ne réussit pas déjà parfaitement. */
        public int blocsInformatifs;
        /** Parmi eux, blocs gagnés ; blocs perdus (comptés sur tous les blocs, référence parfaite comprise). */
        public int blocsGagnes;
        public int blocsPerdus;
        /** Rang à donner à un nouveau post à la prédiction (dernier rang connu + 1). */
        public double rangSuivant = Double.NaN;
        /** Tranche de chaque classe pour CE modèle, ex. {faible="0-25", eleve="26+"}. */
        public java.util.LinkedHashMap<String, String> tranches;

        public boolean fiable() {
            return FIABLE.equals(verdict);
        }

        /**
         * Ce que contient chaque classe de ce modèle, en clair : {faible="0 à 25 réactions",
         * eleve="26 réactions ou plus"}. Vide pour un ancien modèle.
         */
        public java.util.Map<String, String> descriptions() {
            java.util.Map<String, String> sortie = new java.util.LinkedHashMap<>();
            if (tranches == null) return sortie;
            String unite = "vues_classe".equals(cible) ? "vues"
                    : "commentaires_classe".equals(cible) ? "commentaires" : "réactions";
            for (java.util.Map.Entry<String, String> e : tranches.entrySet()) {
                String plage = e.getValue();
                String texte;
                if (plage.endsWith("+")) {
                    texte = plage.substring(0, plage.length() - 1) + " " + unite + " ou plus";
                } else if (plage.contains("-")) {
                    String[] bornes = plage.split("-");
                    texte = bornes[0] + " à " + bornes[1] + " " + unite;
                } else {
                    texte = plage + " " + unite;
                }
                sortie.put(e.getKey(), texte);
            }
            return sortie;
        }

        public String resume() {
            if (INSUFFISANT.equals(verdict) && Double.isNaN(accuracy)) {
                return String.format("%s : %s (%d posts, minimum %d)", cible, verdict, n, MIN_INSTANCES);
            }
            StringBuilder s = new StringBuilder(String.format(
                    "%s : %s - %s, exactitude dans le temps %.1f%% ± %.1f (référence %.1f%%, %d tests sur %d blocs, %d posts), "
                            + "Brier %.3f (référence %.3f)",
                    cible, verdict, modele, accuracy * 100, erreurStandard * 100,
                    baseline * 100, nbTests, nbBlocs, n, brier, brierBaseline));
            if (!Double.isNaN(temporel)) {
                s.append(String.format(", dernier bloc %.0f%% (référence %.0f%%)",
                        temporel * 100, temporelBaseline * 100));
                if (temporelBaseline >= 0.995) {
                    s.append(temporel >= temporelBaseline - 1e-9
                            ? " [égalité avec une référence parfaite : bloc sans information]"
                            : " [!] sur ce bloc, la référence fait mieux que le modèle");
                }
            }
            if (blocsInformatifs > 0) {
                s.append(String.format(", meilleur que la référence dans %d bloc(s) sur %d (hors blocs où elle est parfaite)",
                        blocsGagnes, blocsInformatifs));
            }
            if (blocsPerdus > 0) {
                s.append(String.format(", moins bon qu'elle dans %d bloc(s)", blocsPerdus));
            }
            if (!Double.isNaN(accuracyAleatoire)) {
                s.append(String.format(", validation aléatoire %.1f%%", accuracyAleatoire * 100));
                String alerte = VerdictFiabilite.alerteEcart(accuracy, accuracyAleatoire);
                if (alerte != null) s.append(alerte);
            }
            return s.toString();
        }
    }

    /** Modèle, entête exacte d'apprentissage et rapport : stockés ensemble. */
    public static class Lot {
        public Classifier modele;
        public Instances entete;
        public Rapport rapport;
    }

    // ------------------------------------------------------------------ étiquettes

    /**
     * Fonction valeur -> classe, avec des seuils appris sur {@code appris} uniquement.
     * Réutilise les fonctions de {@link FacebookEncoder}, source de vérité des classes.
     */
    static Function<Double, String> etiqueteur(String cible, double[] appris) {
        if (appris.length == 0) throw new IllegalArgumentException("Aucune valeur pour apprendre les seuils de " + cible);

        List<Double> triees = new ArrayList<>();
        for (double v : appris) triees.add(v);
        triees.sort(Double::compareTo);

        if (cible.equals("reactions_classe")) {
            double s = FacebookEncoder.seuilReactions(triees);
            return v -> FacebookEncoder.classifierReactions(v, s);
        }
        if (cible.equals("commentaires_classe")) {
            double s = FacebookEncoder.seuilCommentaires(triees);
            return v -> FacebookEncoder.classifierCommentaires(v, s);
        }
        if (cible.equals("vues_classe")) {
            List<Long> seuils = FacebookEncoder.seuilsVues(triees);
            return v -> FacebookEncoder.classifierVues(v, seuils);
        }
        throw new IllegalArgumentException("Cible inconnue : " + cible);
    }

    // ------------------------------------------------------------------ préparation

    /**
     * Jeu d'une cible : caractéristiques, classe (par son nom) et colonne numérique
     * {@value #COL_NUM} (valeur brute servant à recalculer les classes dans chaque pli).
     * L'ordre des lignes est conservé : le CSV est chronologique.
     */
    public static Instances preparer(Instances data, String cible) throws Exception {
        Instances d = retirerAttributsExclus(new Instances(data));
        // Mesure absente (NULL) : la ligne n'a pas de classe pour cette cible, on l'écarte (jamais lue comme 0).
        d = WekaFacebookClassification.retirerNonApplicable(d, cible);
        Attribute source = d.attribute(cible.replace("_classe", ""));
        if (source == null) throw new IllegalStateException("Colonne numérique absente pour " + cible);
        d.insertAttributeAt(new Attribute(COL_NUM), d.numAttributes());
        int iNum = d.attribute(COL_NUM).index();
        for (int i = 0; i < d.numInstances(); i++) d.instance(i).setValue(iNum, d.instance(i).value(source));
        d = WekaFacebookClassification.retirerAutresCibles(d, cible);
        d.setClass(d.attribute(cible));
        return d;
    }

    /** Retire les variables de {@link #ATTRIBUTS_EXCLUS} présentes ; l'ordre des lignes est conservé. */
    static Instances retirerAttributsExclus(Instances d) throws Exception {
        List<Integer> indices = new ArrayList<>();
        for (String nom : ATTRIBUTS_EXCLUS) {
            Attribute a = d.attribute(nom);
            if (a != null) indices.add(a.index());
        }
        if (indices.isEmpty()) return d;
        Remove filtre = new Remove();
        filtre.setAttributeIndicesArray(indices.stream().mapToInt(Integer::intValue).toArray());
        filtre.setInputFormat(d);
        return Filter.useFilter(d, filtre);
    }

    public static Instances retirerNum(Instances d, String cible) throws Exception {
        Remove filtre = new Remove();
        filtre.setAttributeIndicesArray(new int[]{d.attribute(COL_NUM).index()});
        filtre.setInputFormat(d);
        Instances sortie = Filter.useFilter(d, filtre);
        sortie.setClass(sortie.attribute(cible));
        return sortie;
    }

    /** Recalcule la classe de l'apprentissage ET du test avec les seuils de l'apprentissage seul. */
    static Instances[] reetiqueter(Instances train, Instances test, String cible) throws Exception {
        int iNum = train.attribute(COL_NUM).index();
        double[] appris = new double[train.numInstances()];
        for (int i = 0; i < appris.length; i++) appris[i] = train.instance(i).value(iNum);
        Function<Double, String> etiquette = etiqueteur(cible, appris);

        Instances tout = new Instances(train);
        for (int i = 0; i < test.numInstances(); i++) tout.add(test.instance(i));

        String[] labels = new String[tout.numInstances()];
        LinkedHashSet<String> valeurs = new LinkedHashSet<>();
        for (int i = 0; i < labels.length; i++) {
            labels[i] = etiquette.apply(tout.instance(i).value(iNum));
            valeurs.add(labels[i]);
        }

        Remove filtre = new Remove();
        filtre.setAttributeIndicesArray(new int[]{tout.attribute(cible).index(), iNum});
        filtre.setInputFormat(tout);
        Instances traite = Filter.useFilter(tout, filtre);
        traite.insertAttributeAt(new Attribute(cible, FacebookEncoder.ordonnerClasses(valeurs)), traite.numAttributes());
        Attribute classe = traite.attribute(cible);
        for (int i = 0; i < labels.length; i++) traite.instance(i).setValue(classe, labels[i]);
        traite.setClass(classe);

        int nTrain = train.numInstances();
        return new Instances[]{
                new Instances(traite, 0, nTrain),
                new Instances(traite, nTrain, traite.numInstances() - nTrain)};
    }

    // ------------------------------------------------------------------ évaluation

    private static class Mesure {
        int correct;
        int correctBase;
        int correctRecent;
        double brier;
        double brierBase;
        int total;

        void ajouter(Mesure o) {
            correct += o.correct;
            correctBase += o.correctBase;
            correctRecent += o.correctRecent;
            brier += o.brier;
            brierBase += o.brierBase;
            total += o.total;
        }
    }

    private static void mesurer(Candidat candidat, Instances train, Instances test, Mesure m) throws Exception {
        int nc = train.numClasses();
        double[] effectifs = new double[nc];
        for (Instance inst : train) effectifs[(int) inst.classValue()]++;
        int majoritaire = 0;
        double[] priors = new double[nc];
        for (int k = 0; k < nc; k++) {
            if (effectifs[k] > effectifs[majoritaire]) majoritaire = k;
            priors[k] = effectifs[k] / train.numInstances();
        }
        // Référence de persistance : classe majoritaire parmi les posts les plus récents de l'apprentissage
        // (l'apprentissage est en ordre chronologique dans la validation dans le temps).
        double[] recents = new double[nc];
        for (int i = Math.max(0, train.numInstances() - FENETRE_RECENTE); i < train.numInstances(); i++) {
            recents[(int) train.instance(i).classValue()]++;
        }
        int majoritaireRecent = 0;
        for (int k = 1; k < nc; k++) if (recents[k] > recents[majoritaireRecent]) majoritaireRecent = k;

        boolean degenere = Arrays.stream(effectifs).filter(e -> e > 0).count() < 2;
        Classifier modele = null;
        if (!degenere) {
            modele = candidat.usine.get();
            modele.buildClassifier(train);
        }

        for (Instance inst : test) {
            int reel = (int) inst.classValue();
            double[] dist = degenere ? priors : modele.distributionForInstance(inst);
            int pred = 0;
            for (int k = 1; k < dist.length; k++) if (dist[k] > dist[pred]) pred = k;
            if (pred == reel) m.correct++;
            if (majoritaire == reel) m.correctBase++;
            if (majoritaireRecent == reel) m.correctRecent++;
            for (int k = 0; k < nc; k++) {
                double y = k == reel ? 1 : 0;
                m.brier += (dist[k] - y) * (dist[k] - y);
                m.brierBase += (priors[k] - y) * (priors[k] - y);
            }
            m.total++;
        }
    }

    static Rapport validationCroisee(Instances prepare, String cible, Candidat candidat) throws Exception {
        double[] acc = new double[REPEATS];
        double sommeBase = 0, sommeBrier = 0, sommeBrierBase = 0;
        for (int r = 0; r < REPEATS; r++) {
            Instances d = new Instances(prepare);
            d.setClass(d.attribute(cible));
            d.randomize(new Random(SEED + r));
            d.stratify(FOLDS);
            Mesure m = new Mesure();
            for (int f = 0; f < FOLDS; f++) {
                Instances[] parts = reetiqueter(d.trainCV(FOLDS, f), d.testCV(FOLDS, f), cible);
                mesurer(candidat, parts[0], parts[1], m);
            }
            acc[r] = (double) m.correct / m.total;
            sommeBase += (double) m.correctBase / m.total;
            sommeBrier += m.brier / m.total;
            sommeBrierBase += m.brierBase / m.total;
        }
        Rapport rapport = new Rapport();
        rapport.cible = cible;
        rapport.modele = candidat.nom;
        rapport.n = prepare.numInstances();
        rapport.accuracy = Arrays.stream(acc).average().orElse(0);
        double variance = Arrays.stream(acc).map(a -> (a - rapport.accuracy) * (a - rapport.accuracy)).sum() / REPEATS;
        rapport.ecartType = Math.sqrt(variance);
        rapport.erreurStandard = Math.sqrt(rapport.accuracy * (1 - rapport.accuracy) / rapport.n);
        rapport.baseline = sommeBase / REPEATS;
        rapport.brier = sommeBrier / REPEATS;
        rapport.brierBaseline = sommeBrierBase / REPEATS;
        return rapport;
    }

    /**
     * Validation dans le temps : on apprend sur les {@value #PART_APPRENTISSAGE_INITIALE} premiers
     * (les plus anciens), on teste sur le bloc suivant, puis on élargit l'apprentissage et on
     * teste le bloc d'après, etc. Les résultats de tous les blocs sont cumulés.
     */
    static Rapport validationTemporelle(Instances prepare, String cible, Candidat candidat) throws Exception {
        Instances d = new Instances(prepare);
        d.setClass(d.attribute(cible));
        int n = d.numInstances();
        int debut = (int) Math.round(n * PART_APPRENTISSAGE_INITIALE);
        int restant = n - debut;
        int blocs = Math.min(BLOCS, restant);

        Mesure total = new Mesure();
        List<Double> accuracyBlocs = new ArrayList<>();
        List<VerdictFiabilite.Bloc> detailBlocs = new ArrayList<>();
        double dernierAcc = Double.NaN, dernierBase = Double.NaN;
        for (int b = 0; b < blocs; b++) {
            int de = debut + (int) Math.round((double) b * restant / blocs);
            int a = debut + (int) Math.round((double) (b + 1) * restant / blocs);
            if (a <= de) continue;
            Instances[] parts = reetiqueter(new Instances(d, 0, de), new Instances(d, de, a - de), cible);
            Mesure mb = new Mesure();
            mesurer(candidat, parts[0], parts[1], mb);
            total.ajouter(mb);
            accuracyBlocs.add((double) mb.correct / mb.total);
            detailBlocs.add(new VerdictFiabilite.Bloc((double) mb.correct / mb.total,
                    (double) mb.correctBase / mb.total, (double) mb.correctRecent / mb.total));
            dernierAcc = (double) mb.correct / mb.total;
            dernierBase = (double) Math.max(mb.correctBase, mb.correctRecent) / mb.total;
        }

        Rapport r = new Rapport();
        r.cible = cible;
        r.modele = candidat.nom;
        r.n = n;
        r.nbTests = total.total;
        r.nbBlocs = accuracyBlocs.size();
        r.accuracy = (double) total.correct / total.total;
        double moyenne = accuracyBlocs.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        r.ecartType = Math.sqrt(accuracyBlocs.stream()
                .mapToDouble(x -> (x - moyenne) * (x - moyenne)).sum() / accuracyBlocs.size());
        r.erreurStandard = Math.sqrt(r.accuracy * (1 - r.accuracy) / total.total);
        r.baselineMajoritaire = (double) total.correctBase / total.total;
        r.baselineRecente = (double) total.correctRecent / total.total;
        // Référence prudente : la meilleure des deux règles naïves.
        r.baseline = Math.max(r.baselineMajoritaire, r.baselineRecente);
        VerdictFiabilite.Constance constance =
                VerdictFiabilite.constance(detailBlocs, r.baselineMajoritaire >= r.baselineRecente);
        r.blocsInformatifs = constance.informatifs();
        r.blocsGagnes = constance.gagnes();
        r.blocsPerdus = constance.perdus();
        r.brier = total.brier / total.total;
        r.brierBaseline = total.brierBase / total.total;
        r.temporel = dernierAcc;
        r.temporelBaseline = dernierBase;
        return r;
    }

    /**
     * Compare les candidats en validation dans le temps, garde le meilleur et rend le verdict.
     * Le choix entre deux candidats rend l'estimation très légèrement optimiste : la marge
     * d'erreur et le gain minimal du verdict absorbent ce biais.
     */
    public static Rapport evaluer(Instances prepare, String cible) throws Exception {
        if (prepare.numInstances() < 2 * FOLDS) {
            Rapport r = new Rapport();
            r.cible = cible;
            r.modele = "aucun";
            r.n = prepare.numInstances();
            r.accuracy = r.baseline = r.ecartType = r.erreurStandard = r.brier = r.brierBaseline = Double.NaN;
            r.verdict = INSUFFISANT;
            return r;
        }

        Rapport meilleur = null;
        Candidat choisi = null;
        for (Candidat c : CANDIDATS) {
            Rapport r = validationTemporelle(prepare, cible, c);
            boolean mieux = meilleur == null || r.accuracy > meilleur.accuracy + 1e-9
                    || (Math.abs(r.accuracy - meilleur.accuracy) <= 1e-9 && r.brier < meilleur.brier);
            if (mieux) {
                meilleur = r;
                choisi = c;
            }
        }

        // Chiffre indicatif (optimiste) pour comparer avec la validation dans le temps.
        meilleur.accuracyAleatoire = validationCroisee(prepare, cible, choisi).accuracy;

        Attribute rang = prepare.attribute(ATTR_RANG);
        if (rang != null) {
            double max = 0;
            for (Instance inst : prepare) max = Math.max(max, inst.value(rang));
            meilleur.rangSuivant = max + 1;
        }

        meilleur.tranches = decrireTranches(prepare, cible);

        if (meilleur.n < MIN_INSTANCES) {
            meilleur.verdict = INSUFFISANT;
        } else if (VerdictFiabilite.margeSuffisante(meilleur.accuracy, meilleur.erreurStandard, meilleur.baseline)
                && new VerdictFiabilite.Constance(meilleur.blocsInformatifs, meilleur.blocsGagnes,
                        meilleur.blocsPerdus).suffisante()) {
            meilleur.verdict = FIABLE;
        } else {
            meilleur.verdict = NON_FIABLE;
        }
        return meilleur;
    }

    /**
     * Tranche de valeurs de chaque classe, avec les seuils appris sur toutes les données du modèle
     * (ce sont aussi ceux des classes de la base et du CSV d'entraînement).
     */
    static java.util.LinkedHashMap<String, String> decrireTranches(Instances prepare, String cible) {
        int iNum = prepare.attribute(COL_NUM).index();
        List<Double> valeurs = new ArrayList<>();
        for (Instance inst : prepare) valeurs.add(inst.value(iNum));
        valeurs.sort(Double::compareTo);
        if (valeurs.isEmpty()) return new java.util.LinkedHashMap<>();
        if (cible.equals("reactions_classe")) {
            return new java.util.LinkedHashMap<>(FacebookEncoder.decrireReactions(
                    FacebookEncoder.seuilReactions(valeurs)));
        }
        if (cible.equals("commentaires_classe")) {
            return new java.util.LinkedHashMap<>(FacebookEncoder.decrireCommentaires(
                    FacebookEncoder.seuilCommentaires(valeurs)));
        }
        return new java.util.LinkedHashMap<>(FacebookEncoder.decrireVues(FacebookEncoder.seuilsVues(valeurs)));
    }

    /** Entraîne le modèle final sur toutes les données (la validation croisée est l'estimation). */
    public static Classifier entrainer(Instances prepare, String cible, String nomModele) throws Exception {
        Candidat candidat = CANDIDATS.stream().filter(c -> c.nom.equals(nomModele)).findFirst()
                .orElse(CANDIDATS.get(0));
        Instances d = retirerNum(prepare, cible);
        Classifier modele = candidat.usine.get();
        modele.buildClassifier(d);
        return modele;
    }

    // ------------------------------------------------------------------ stockage

    public static byte[] serialiser(Classifier modele, Instances entete, Rapport rapport) throws IOException {
        ByteArrayOutputStream octets = new ByteArrayOutputStream();
        try (ObjectOutputStream sortie = new ObjectOutputStream(octets)) {
            sortie.writeObject(modele);
            Instances enteteSerie = new Instances(entete, 0);
            // Le rang à donner à un nouveau post voyage dans l'entête : tous les consommateurs du
            // modèle (simulation, recommandations) reçoivent cet entête.
            if (!Double.isNaN(rapport.rangSuivant)) {
                enteteSerie.setRelationName(PREFIXE_RANG + rapport.rangSuivant);
            }
            sortie.writeObject(enteteSerie);
            sortie.writeObject(rapport);
        }
        return octets.toByteArray();
    }

    /**
     * Valeur à utiliser à la prédiction pour une variable de contexte qui ne vient pas du post
     * saisi (aujourd'hui : {@value #ATTR_RANG}). {@code null} si l'attribut n'est pas concerné.
     */
    public static Double valeurContexte(Instances entete, String nomAttribut) {
        if (!ATTR_RANG.equals(nomAttribut)) return null;
        String nom = entete.relationName();
        int i = nom == null ? -1 : nom.indexOf(PREFIXE_RANG);
        if (i < 0) return null;
        try {
            return Double.parseDouble(nom.substring(i + PREFIXE_RANG.length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Relit un lot ; un ancien enregistrement (modèle seul) rend entête et rapport nuls. */
    public static Lot deserialiser(byte[] donnees) throws IOException, ClassNotFoundException {
        Lot lot = new Lot();
        try (ObjectInputStream entree = new ObjectInputStream(new ByteArrayInputStream(donnees))) {
            lot.modele = (Classifier) entree.readObject();
            try {
                lot.entete = (Instances) entree.readObject();
                lot.rapport = (Rapport) entree.readObject();
            } catch (EOFException ancienFormat) {
                lot.entete = null;
                lot.rapport = null;
            }
        }
        return lot;
    }
}
