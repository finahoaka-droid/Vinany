package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;

/** Table de référence, remplie par les scripts SQL et seulement lue par l'application. */
@Getter
@Entity
@Table(name = "type_rattachement")
public class TypeRattachement {

	/** Aucun jeton conservé. */
	public static final String NON_ENREGISTREE = "NON_ENREGISTREE";
	/** Jeton chiffré dans acces_facebook. */
	public static final String ENREGISTREE = "ENREGISTREE";

	@Id
	@Column(name = "code", nullable = false, length = 100)
	private String code;

	@Column(name = "libelle", nullable = false, length = 100)
	private String libelle;
}
