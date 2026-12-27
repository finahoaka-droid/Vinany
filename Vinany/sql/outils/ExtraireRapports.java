import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.vinany.weka.ModelQuality;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lit les rapports enregistrés dans les modèles de la base, pour 03_reprise_controlee.sql.
 * Lecture seule. Variables d'environnement : DB_URL, DB_USERNAME, DB_PASSWORD.
 * Les modèles sont des objets Java sérialisés : à n'utiliser que sur une base de confiance.
 */
public class ExtraireRapports {

    public static void main(String[] args) throws Exception {
        List<Map<String, Object>> fiches = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(
                System.getenv("DB_URL"), System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD"));
             ResultSet rs = conn.createStatement().executeQuery(
                     "SELECT id, modele_binaire FROM modeles_classification_facebook "
                             + "WHERE modele_binaire IS NOT NULL ORDER BY id")) {
            while (rs.next()) {
                byte[] octets = rs.getBytes(2);
                ModelQuality.Lot lot;
                try {
                    lot = ModelQuality.deserialiser(octets);
                } catch (Exception e) {
                    System.err.println("Modèle " + rs.getInt(1) + " illisible : " + e.getClass().getSimpleName());
                    continue;
                }
                if (lot.rapport == null || lot.entete == null) {
                    System.err.println("Modèle " + rs.getInt(1) + " sans rapport : ancien format.");
                    continue;
                }
                StringBuilder schema = new StringBuilder();
                for (int i = 0; i < lot.entete.numAttributes(); i++) {
                    schema.append(lot.entete.attribute(i)).append('\n');
                }
                Map<String, Object> rapport = new LinkedHashMap<>();
                for (var champ : ModelQuality.Rapport.class.getFields()) {
                    Object valeur = champ.get(lot.rapport);
                    rapport.put(champ.getName(), valeur instanceof Double d && !Double.isFinite(d) ? null : valeur);
                }
                Map<String, Object> fiche = new LinkedHashMap<>();
                fiche.put("id", rs.getInt(1));
                fiche.put("empreinte", sha256(octets));
                fiche.put("algorithme", lot.rapport.modele);
                fiche.put("verdict", lot.rapport.verdict);
                fiche.put("nbPublications", lot.rapport.n);
                fiche.put("seuils", lot.rapport.tranches);
                fiche.put("rapport", rapport);
                fiche.put("empreinteSchema", sha256(schema.toString().getBytes(StandardCharsets.UTF_8)));
                fiche.put("format", "MODELE_ENTETE_RAPPORT");
                fiches.add(fiche);
            }
        }
        System.out.println(new ObjectMapper().writeValueAsString(fiches));
    }

    private static String sha256(byte[] octets) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(octets));
    }
}
