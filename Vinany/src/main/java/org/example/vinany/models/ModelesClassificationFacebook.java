package org.example.vinany.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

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

	@Column(name="modele_binaire", unique = false, nullable = false)
	@NotNull(message = "ModeleBinaire cannot be null")
	private byte[] modeleBinaire;

	/** Âge de la publication attendu par le modèle : 0 avant publication, 3 ou 24 heures après. */
	@Column(name="moment_heures", insertable = false, updatable = false)
	private Integer momentHeures;
}

