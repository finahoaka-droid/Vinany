package org.example.vinany.weka;

import weka.classifiers.Classifier;
import weka.classifiers.trees.J48;
import weka.classifiers.trees.RandomForest;
import weka.classifiers.trees.RandomTree;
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
import java.util.List;
import java.util.Random;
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
 *   <li><b>test final</b> : les derniers mois ({@link PartageTemporel}) ne servent ni au choix du modèle, ni
 *       aux bornes, ni à l'entraînement ; le modèle conservé y est mesuré une seule fois ;</li>
 *   <li>bornes des classes ({@link BornesDynamiques}) recalculées à chaque étape sur l'apprentissage seul,
 *       pour qu'aucune information du test ne serve à définir les classes ;</li>
 *   <li>variables de position dans le temps ({@link #ATTRIBUTS_EXCLUS}) retirées des modèles : un compteur
 *       qui croît à chaque post ne se généralise pas à un post futur et laisse le modèle lire l'époque ;</li>
 *   <li>verdict explicite, selon les règles de {@link VerdictFiabilite} : marge à 95 % et constance bloc par
 *       bloc, puis test final. FIABLE s'il confirme, A_CONFIRMER si son écart reste dans la marge d'erreur,
 *       NON_FIABLE sinon, INSUFFISANT s'il y a trop peu de publications ;</li>
 *   <li>confiance d'une prédiction : elle est élevée quand sa probabilité atteint celle des 30 % de
 *       prédictions les plus nettes de la validation dans le temps.</li>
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
    static final String COL_NIVEAU = "__niveau";
    static final String COL_RESERVE = "__reserve";
    /** Colonnes de travail : jamais vues par un modèle. */
    private static final List<String> COLONNES_TRAVAIL = List.of(COL_NUM, COL_NIVEAU, COL_RESERVE);
    /** Colonne du CSV : 1 pour une publication gardée pour le test final. */
    public static final String ATTR_RESERVE = "reserve_test";

    public static final String FIABLE = "FIABLE";
    public static final String NON_FIABLE = "NON_FIABLE";
    public static final String INSUFFISANT = "INSUFFISANT";
    /** Règles respectées dans le temps, mais test final trop court pour conclure. */
    public static final String A_CONFIRMER = "A_CONFIRMER";

    /** Part des prédictions les plus nettes appelées « confiance élevée ». */
    static final double PART_CONFIANTE = 0.3;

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
                foret.setNumExecutionSlots(0); // tous les cœurs, même résultat
                return foret;
            }),
            new Candidat("Random Forest régularisé", () -> {
                RandomForest foret = new RandomForest();
                foret.setNumIterations(200);
                foret.setSeed(1);
                foret.setNumExecutionSlots(0); // tous les cœurs, même résultat
                RandomTree arbre = (RandomTree) foret.getClassifier();
                arbre.setMinNum(5); // cinq publications par feuille : moins de cas particuliers appris par cœur
                return foret;
            }),
            new Candidat("Random Forest très régularisé", () -> {
                RandomForest foret = new RandomForest();
                foret.setNumIterations(200);
                foret.setSeed(1);
                foret.setNumExecutionSlots(0);
                ((RandomTree) foret.getClassifier()).setMinNum(10);
                return foret;
            }));

    /** Résultat d'évaluation conservé avec le modèle. */
    public static class Rapport implements Serializable {
        private static final long serialVersionUID = 1L;
        public String cible;
        public String modele;
        public String verdict;
        public int n;
        public double accuracy;          // validation dans le temps, 0..1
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
        /** Bornes relatives au niveau de la page. Absentes d'un ancien modèle, dont les tranches sont fixes. */
        public BornesDynamiques bornes;
        /** Test final sur les derniers mois, jamais vus par le modèle. */
        public int nbTestFinal;
        public double accuracyTestFinal = Double.NaN;
        public double baselineTestFinal = Double.NaN;
        /** Marge d'erreur à 95 % de l'écart entre ces deux exactitudes. */
        public double margeTestFinal = Double.NaN;
        /**
         * Probabilité à partir de laquelle une prédiction est dite de confiance élevée. {@code null} si les
         * prédictions les plus nettes ne battaient pas la référence, ou pour un ancien modèle.
         */
        public Double seuilConfiance;
        /** Exactitude observée au-dessus et en dessous du seuil, dans la validation dans le temps. */
        public double accuracyConfiante = Double.NaN;
        public double accuracyModeree = Double.NaN;
        /** Part des prédictions qui confondent faible et élevé. NaN pour un modèle à deux classes. */
        public double erreursGraves = Double.NaN;
        /** Âge de la publication, en heures, attendu par le modèle. 0 : avant publication. */
        public int momentHeures;
        /** Exactitude gagnée par rapport au modèle d'avant publication, sur les mêmes publications. */
        public double gainPremieresHeures = Double.NaN;
        /** Marge d'erreur à 95 % de ce gain. */
        public double margeGain = Double.NaN;
        /** Prédictions de la validation dans le temps, le temps de comparer deux modèles. */
        private transient List<Essai> essais;

        /** Un modèle de suivi ne sert que si son gain sur l'estimation d'avant publication dépasse sa marge. */
        public boolean apportePremieresHeures() {
            return gainPremieresHeures > margeGain;
        }

        public boolean fiable() {
            return FIABLE.equals(verdict);
        }

        VerdictFiabilite.TestFinal testFinal() {
            return VerdictFiabilite.testFinal(nbTestFinal, accuracyTestFinal - baselineTestFinal, margeTestFinal);
        }

        /** Contenu de chaque classe au niveau actuel de la page. Un ancien modèle garde ses tranches fixes. */
        public java.util.Map<String, String> descriptions(double niveau) {
            if (bornes == null || Double.isNaN(niveau)) return descriptions();
            return decrire(bornes.tranches(niveau));
        }

        /**
         * Ce que contient chaque classe de ce modèle, en clair : {faible="0 à 25 réactions",
         * eleve="26 réactions ou plus"}. Vide pour un ancien modèle.
         */
        public java.util.Map<String, String> descriptions() {
            return decrire(tranches);
        }

        private java.util.Map<String, String> decrire(java.util.Map<String, String> tranches) {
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
            if (nbTestFinal > 0) {
                s.append(String.format(", test final sur les %d derniers posts %.1f%% (référence %.1f%%, écart à ± %.1f)%s",
                        nbTestFinal, accuracyTestFinal * 100, baselineTestFinal * 100, margeTestFinal * 100,
                        switch (testFinal()) {
                            case CONFIRME -> "";
                            case INCERTAIN -> " [!] écart dans la marge d'erreur, à confirmer sur d'autres posts";
                            case CONTREDIT -> " [!] le modèle fait moins bien que la référence sur ces posts";
                        }));
            } else {
                s.append(", pas assez de posts récents pour un test final");
            }
            if (seuilConfiance != null) {
                s.append(String.format(", %.1f%% de réussite quand la probabilité dépasse %.0f%% (%.1f%% sinon)",
                        accuracyConfiante * 100, seuilConfiance * 100, accuracyModeree * 100));
            }
            if (!Double.isNaN(erreursGraves)) {
                s.append(String.format(", %.1f%% d'erreurs graves (faible pris pour élevé, ou l'inverse)",
                        erreursGraves * 100));
            }
            if (!Double.isNaN(gainPremieresHeures)) {
                s.append(String.format(", %+.1f points par rapport à l'estimation d'avant publication (marge ± %.1f)%s",
                        gainPremieresHeures * 100, margeGain * 100,
                        apportePremieresHeures() ? "" : " [!] gain trop faible, modèle non retenu"));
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

    // ------------------------------------------------------------------ préparation

    /**
     * Jeu d'une cible : caractéristiques, classe et colonnes de travail (valeur brute, niveau de la page,
     * réserve du test final). L'ordre des lignes est conservé : le CSV est chronologique.
     */
    public static Instances preparer(Instances data, String cible) throws Exception {
        return preparer(data, cible, PremieresHeures.AVANT_PUBLICATION);
    }

    /**
     * Le même jeu à un moment donné. Seules les mesures connues à cet âge sont gardées : le modèle ne voit
     * jamais une information plus tardive. Une publication sans cette mesure est écartée.
     */
    public static Instances preparer(Instances data, String cible, int moment) throws Exception {
        String mesure = cible.replace("_classe", "");
        Instances d = new Instances(data);
        // Mesure absente ou niveau inconnu : la ligne n'a pas de classe pour cette cible, on l'écarte.
        d = WekaFacebookClassification.retirerNonApplicable(d, cible);
        copier(d, mesure, COL_NUM);
        copier(d, NiveauPage.PREFIXE + mesure + "_recent", COL_NIVEAU);
        copier(d, ATTR_RESERVE, COL_RESERVE);
        d = retirer(d, ATTRIBUTS_EXCLUS);
        for (int autre : PremieresHeures.MOMENTS) {
            if (autre != moment) d = retirer(d, PremieresHeures.colonnes(autre));
        }
        if (moment != PremieresHeures.AVANT_PUBLICATION) {
            Attribute recus = d.attribute(PremieresHeures.colonneCommentaires(moment));
            if (recus == null) {
                throw new IllegalStateException("Mesures à " + moment + " h absentes du CSV d'entraînement.");
            }
            d.deleteWithMissing(recus);
        }
        d = WekaFacebookClassification.retirerAutresCibles(d, cible);
        d.setClass(d.attribute(cible));
        return d;
    }

    private static void copier(Instances d, String source, String copie) {
        Attribute origine = d.attribute(source);
        if (origine == null) {
            throw new IllegalStateException("Colonne " + source + " absente du CSV d'entraînement. "
                    + "Relancer une collecte pour le régénérer.");
        }
        d.insertAttributeAt(new Attribute(copie), d.numAttributes());
        int index = d.attribute(copie).index();
        for (Instance ligne : d) ligne.setValue(index, ligne.value(d.attribute(source)));
    }

    /** Retire les colonnes présentes parmi celles demandées ; l'ordre des lignes est conservé. */
    static Instances retirer(Instances d, List<String> noms) throws Exception {
        int[] indices = noms.stream().map(d::attribute).filter(java.util.Objects::nonNull)
                .mapToInt(Attribute::index).toArray();
        if (indices.length == 0) return d;
        Remove filtre = new Remove();
        filtre.setAttributeIndicesArray(indices);
        filtre.setInputFormat(d);
        return Filter.useFilter(d, filtre);
    }

    /** Lignes réservées au test final, ou au contraire toutes les autres. */
    static Instances selectionner(Instances prepare, boolean reservees) {
        Instances sortie = new Instances(prepare, 0);
        int index = prepare.attribute(COL_RESERVE).index();
        for (Instance ligne : prepare) if ((ligne.value(index) == 1) == reservees) sortie.add(ligne);
        return sortie;
    }

    static BornesDynamiques apprendreBornes(Instances apprentissage) {
        return BornesDynamiques.apprendre(
                apprentissage.attributeToDoubleArray(apprentissage.attribute(COL_NUM).index()),
                apprentissage.attributeToDoubleArray(apprentissage.attribute(COL_NIVEAU).index()));
    }

    /** Recalcule la classe avec ces bornes et retire les colonnes de travail. */
    static Instances etiqueter(Instances d, String cible, BornesDynamiques bornes) throws Exception {
        int iNum = d.attribute(COL_NUM).index();
        int iNiveau = d.attribute(COL_NIVEAU).index();
        List<String> aRetirer = new ArrayList<>(COLONNES_TRAVAIL);
        aRetirer.add(cible);

        Instances source = new Instances(d);
        source.setClassIndex(-1); // Remove refuse de retirer l'attribut de classe courant
        Instances traite = retirer(source, aRetirer);
        traite.insertAttributeAt(new Attribute(cible, bornes.classes()), traite.numAttributes());
        Attribute classe = traite.attribute(cible);
        for (int i = 0; i < d.numInstances(); i++) {
            Instance ligne = d.instance(i);
            traite.instance(i).setValue(classe, bornes.classer(ligne.value(iNum), ligne.value(iNiveau)));
        }
        traite.setClass(classe);
        return traite;
    }

    /** Étiquette l'apprentissage ET le test avec les bornes de l'apprentissage seul. */
    static Instances[] reetiqueter(Instances train, Instances test, String cible) throws Exception {
        BornesDynamiques bornes = apprendreBornes(train);
        return new Instances[]{etiqueter(train, cible, bornes), etiqueter(test, cible, bornes)};
    }

    // ------------------------------------------------------------------ évaluation

    /** Une prédiction de test : probabilité de la classe choisie, et qui avait raison. */
    private record Essai(double probabilite, boolean juste, boolean justeBase, boolean justeRecent, boolean grave) {
    }

    private static class Mesure {
        final List<Essai> essais = new ArrayList<>();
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
            essais.addAll(o.essais);
        }

        boolean referenceMajoritaire() {
            return correctBase >= correctRecent;
        }
    }

    private static int gagnes(List<Essai> essais, boolean majoritaire) {
        return (int) essais.stream()
                .filter(e -> e.juste && !(majoritaire ? e.justeBase : e.justeRecent)).count();
    }

    private static int perdus(List<Essai> essais, boolean majoritaire) {
        return (int) essais.stream()
                .filter(e -> !e.juste && (majoritaire ? e.justeBase : e.justeRecent)).count();
    }

    private static double exactitude(List<Essai> essais) {
        return (double) essais.stream().filter(Essai::juste).count() / essais.size();
    }

    /**
     * Seuil de confiance : la probabilité dépassée par les prédictions les plus nettes. Il est fixé sans
     * regarder les réussites, puis gardé seulement si ces prédictions battent la référence sur les mêmes
     * posts, et réussissent plus souvent que les autres.
     */
    private static void apprendreConfiance(Rapport r, Mesure m) {
        double[] probabilites = m.essais.stream().mapToDouble(Essai::probabilite).sorted().toArray();
        double seuil = probabilites[(int) Math.floor(probabilites.length * (1 - PART_CONFIANTE))];
        List<Essai> nettes = m.essais.stream().filter(e -> e.probabilite >= seuil).toList();
        List<Essai> autres = m.essais.stream().filter(e -> e.probabilite < seuil).toList();
        if (autres.isEmpty()) return;
        int gagnes = gagnes(nettes, m.referenceMajoritaire());
        int perdus = perdus(nettes, m.referenceMajoritaire());
        double ecart = (double) (gagnes - perdus) / nettes.size();
        if (ecart <= VerdictFiabilite.margeEcart(gagnes, perdus, nettes.size())) return;
        if (exactitude(nettes) <= exactitude(autres)) return;
        r.seuilConfiance = seuil;
        r.accuracyConfiante = exactitude(nettes);
        r.accuracyModeree = exactitude(autres);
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
            m.essais.add(new Essai(dist[pred], pred == reel, majoritaire == reel, majoritaireRecent == reel,
                    Math.abs(pred - reel) == 2));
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
        boolean troisClasses = true;
        double dernierAcc = Double.NaN, dernierBase = Double.NaN;
        for (int b = 0; b < blocs; b++) {
            int de = debut + (int) Math.round((double) b * restant / blocs);
            int a = debut + (int) Math.round((double) (b + 1) * restant / blocs);
            if (a <= de) continue;
            Instances[] parts = reetiqueter(new Instances(d, 0, de), new Instances(d, de, a - de), cible);
            troisClasses &= parts[0].numClasses() == 3;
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
        r.essais = total.essais;
        if (troisClasses) r.erreursGraves = (double) total.essais.stream().filter(Essai::grave).count() / total.total;
        apprendreConfiance(r, total);
        return r;
    }

    /**
     * Compare les candidats en validation dans le temps, garde le meilleur et rend le verdict.
     * Le choix entre deux candidats rend l'estimation très légèrement optimiste : la marge
     * d'erreur et le gain minimal du verdict absorbent ce biais.
     */
    public static Rapport evaluer(Instances toutes, String cible) throws Exception {
        return evaluer(toutes, cible, true);
    }

    /**
     * Évalue un modèle de suivi, puis le compare au modèle d'avant publication sur les mêmes publications.
     *
     * @param toutes jeu préparé pour ce moment
     */
    public static Rapport evaluerSuivi(Instances toutes, String cible, int moment) throws Exception {
        Rapport avec = evaluer(toutes, cible, false);
        avec.momentHeures = moment;
        if (avec.essais == null) return avec;
        Rapport sans = choisir(selectionner(retirer(toutes, PremieresHeures.colonnes(moment)), false), cible);
        int gagnes = 0;
        int perdus = 0;
        for (int i = 0; i < avec.essais.size(); i++) {
            boolean juste = avec.essais.get(i).juste;
            boolean justeSans = sans.essais.get(i).juste;
            if (juste && !justeSans) gagnes++;
            if (!juste && justeSans) perdus++;
        }
        avec.gainPremieresHeures = avec.accuracy - sans.accuracy;
        avec.margeGain = VerdictFiabilite.margeEcart(gagnes, perdus, avec.essais.size());
        return avec;
    }

    /** Meilleur candidat en validation dans le temps. */
    private static Rapport choisir(Instances prepare, String cible) throws Exception {
        Rapport meilleur = null;
        for (Candidat c : CANDIDATS) {
            Rapport r = validationTemporelle(prepare, cible, c);
            boolean mieux = meilleur == null || r.accuracy > meilleur.accuracy + 1e-9
                    || (Math.abs(r.accuracy - meilleur.accuracy) <= 1e-9 && r.brier < meilleur.brier);
            if (mieux) meilleur = r;
        }
        return meilleur;
    }

    private static Candidat candidat(String nom) {
        return CANDIDATS.stream().filter(c -> c.nom.equals(nom)).findFirst().orElse(CANDIDATS.get(0));
    }

    private static Rapport evaluer(Instances toutes, String cible, boolean avecAleatoire) throws Exception {
        Instances prepare = selectionner(toutes, false);
        Instances reserve = selectionner(toutes, true);
        if (prepare.numInstances() < 2 * FOLDS) {
            Rapport r = new Rapport();
            r.cible = cible;
            r.modele = "aucun";
            r.n = prepare.numInstances();
            r.accuracy = r.baseline = r.ecartType = r.erreurStandard = r.brier = r.brierBaseline = Double.NaN;
            r.verdict = INSUFFISANT;
            return r;
        }

        Rapport meilleur = choisir(prepare, cible);
        Candidat choisi = candidat(meilleur.modele);

        // Chiffre indicatif (optimiste) pour comparer avec la validation dans le temps.
        if (avecAleatoire) meilleur.accuracyAleatoire = validationCroisee(prepare, cible, choisi).accuracy;

        Attribute rang = prepare.attribute(ATTR_RANG);
        if (rang != null) {
            double max = 0;
            for (Instance inst : prepare) max = Math.max(max, inst.value(rang));
            meilleur.rangSuivant = max + 1;
        }

        meilleur.bornes = apprendreBornes(prepare);
        // Tranches au niveau le plus récent. La prédiction les recalcule au niveau du jour.
        double dernierNiveau = toutes.lastInstance().value(toutes.attribute(COL_NIVEAU));
        meilleur.tranches = new java.util.LinkedHashMap<>(meilleur.bornes.tranches(dernierNiveau));

        // Test final : une seule mesure, après le choix du modèle.
        if (reserve.numInstances() >= PartageTemporel.MIN_RESERVE) {
            Mesure m = new Mesure();
            Instances[] parts = reetiqueter(prepare, reserve, cible);
            mesurer(choisi, parts[0], parts[1], m);
            meilleur.nbTestFinal = m.total;
            meilleur.accuracyTestFinal = (double) m.correct / m.total;
            meilleur.baselineTestFinal = (double) Math.max(m.correctBase, m.correctRecent) / m.total;
            meilleur.margeTestFinal = VerdictFiabilite.margeEcart(gagnes(m.essais, m.referenceMajoritaire()),
                    perdus(m.essais, m.referenceMajoritaire()), m.total);
        }

        if (meilleur.n < MIN_INSTANCES) {
            meilleur.verdict = INSUFFISANT;
        } else if (VerdictFiabilite.margeSuffisante(meilleur.accuracy, meilleur.erreurStandard, meilleur.baseline)
                && new VerdictFiabilite.Constance(meilleur.blocsInformatifs, meilleur.blocsGagnes,
                        meilleur.blocsPerdus).suffisante()) {
            meilleur.verdict = switch (meilleur.testFinal()) {
                case CONFIRME -> FIABLE;
                case INCERTAIN -> A_CONFIRMER;
                case CONTREDIT -> NON_FIABLE;
            };
        } else {
            meilleur.verdict = NON_FIABLE;
        }
        return meilleur;
    }

    /**
     * Entraîne le modèle conservé, sans les derniers mois : c'est exactement celui qui a passé le test final.
     * L'entête rendue décrit les variables et les classes attendues à la prédiction.
     */
    public static Lot entrainer(Instances toutes, String cible, Rapport rapport) throws Exception {
        Candidat candidat = candidat(rapport.modele);
        Instances d = etiqueter(selectionner(toutes, false), cible, rapport.bornes);
        Lot lot = new Lot();
        lot.modele = candidat.usine.get();
        lot.modele.buildClassifier(d);
        lot.entete = new Instances(d, 0);
        lot.rapport = rapport;
        return lot;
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
