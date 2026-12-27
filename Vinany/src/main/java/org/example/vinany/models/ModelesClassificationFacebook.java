package org.example.vinany.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Setter
@Getter
@Entity
@Table(name="modeles_classification_facebook")
public class ModelesClassificationFacebook {

	public static final String COMPATIBLE = "COMPATIBLE";
	public static final String INCOMPATIBLE = "INCOMPATIBLE";
	public static final String NON_VERIFIE = "NON_VERIFIE";

	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	@Column(name="id", unique = true, nullable = false)
	private Integer id;

	@Column(name="nom_modele", unique = false, nullable = false)
	@NotNull(message = "NomModele cannot be null")
	@Size(max = 2147483647)
	private String nomModele;

	@Column(name="variable_cible", unique = false, nullable = false)
	@NotNull(message = "VariableCible cannot be null")
	@Size(max = 2147483647)
	private String variableCible;

	@Column(name="accuracy", unique = false, nullable = true)
	private Double accuracy;

	@Column(name="date_entrainement", unique = false, nullable = true)
	private java.time.LocalDateTime dateEntrainement;

	/** Objet Java sérialisé, écrit par l'entraînement seulement. Ne sort pas de l'API et n'y entre pas. */
	@JsonIgnore
	@Column(name="modele_binaire", unique = false, nullable = false, updatable = false)
	private byte[] modeleBinaire;

	/** Page propriétaire de la ligne. Fixée par le serveur à la création, jamais par une requête. */
	@JsonIgnore
	@Column(name="rattachement_id", updatable = false)
	private UUID rattachementId;

	/** Entraînement qui a produit ce modèle. */
	@JsonIgnore
	@Column(name="execution_id", updatable = false)
	private UUID executionId;

	// Description tirée du modèle enregistré. L'API la présente avec VersionModele.

	@JsonIgnore
	@Column(name="algorithme_code", length = 100)
	private String algorithmeCode;

	@JsonIgnore
	@Column(name="verdict_code", length = 100)
	private String verdictCode;

	/** Un modèle incompatible reste consultable, mais ne sert plus à prédire. */
	@JsonIgnore
	@Column(name="compatibilite_code", nullable = false, length = 100)
	private String compatibiliteCode = NON_VERIFIE;

	@JsonIgnore
	@Column(name="nb_publications")
	private Integer nbPublications;

	@JsonIgnore
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name="seuils")
	private Map<String, String> seuils;

	@JsonIgnore
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name="rapport")
	private Map<String, Object> rapport;

	@JsonIgnore
	@Column(name="empreinte_schema", length = 64)
	private String empreinteSchema;

	@JsonIgnore
	@Column(name="format_modele", length = 50)
	private String formatModele;
}

