package org.example.vinany.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Setter
@Getter
@Entity
@Table(name="modeles_classification_facebook")
public class ModelesClassificationFacebook {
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
}

