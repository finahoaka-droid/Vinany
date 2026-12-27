package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/** Collecte, entraînement ou reprise d'une page. Une seule tâche est active par page. Aucun jeton n'y est écrit. */
@Setter
@Getter
@Entity
@Table(name = "execution")
public class Execution {

	public static final String COLLECTE = "COLLECTE";
	public static final String ENTRAINEMENT = "ENTRAINEMENT";

	public static final String EN_ATTENTE = "EN_ATTENTE";
	public static final String EN_COURS = "EN_COURS";
	public static final String TERMINE = "TERMINE";
	public static final String PARTIEL = "PARTIEL";
	public static final String ERREUR = "ERREUR";

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false)
	private UUID id;

	@Column(name = "rattachement_id", nullable = false, updatable = false)
	private UUID rattachementId;

	@Column(name = "type_code", nullable = false, updatable = false, length = 100)
	private String typeCode;

	@Column(name = "etat_code", nullable = false, length = 100)
	private String etatCode;

	@Column(name = "etape_code", length = 100)
	private String etapeCode;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "parametres", updatable = false)
	private Map<String, Object> parametres;

	@Column(name = "date_creation", nullable = false, updatable = false)
	private OffsetDateTime dateCreation = OffsetDateTime.now();

	@Column(name = "date_debut")
	private OffsetDateTime dateDebut;

	@Column(name = "date_fin")
	private OffsetDateTime dateFin;

	/** Dernier signe de vie de la tâche. */
	@Column(name = "date_battement")
	private OffsetDateTime dateBattement;

	@Column(name = "progression_actuelle")
	private Integer progressionActuelle;

	@Column(name = "progression_totale")
	private Integer progressionTotale;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "resultat")
	private Map<String, Object> resultat;

	/** Encodage des publications utilisé par un entraînement. */
	@Column(name = "version_encodeur", length = 50)
	private String versionEncodeur;

	/** Empreinte SHA-256 du jeu d'apprentissage : deux entraînements au même jeu donnent les mêmes modèles. */
	@Column(name = "empreinte_donnees", length = 64)
	private String empreinteDonnees;

	public boolean estActive() {
		return EN_ATTENTE.equals(etatCode) || EN_COURS.equals(etatCode);
	}
}
