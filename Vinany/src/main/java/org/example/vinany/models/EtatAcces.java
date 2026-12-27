package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;

/** Table de référence, remplie par les scripts SQL et seulement lue par l'application. */
@Getter
@Entity
@Table(name = "etat_acces")
public class EtatAcces {

	/** Identité et droits confirmés par Meta. */
	public static final String VALIDE = "VALIDE";
	/** Identité confirmée. Meta ne permet pas de vérifier les droits et l'échéance de ce jeton. */
	public static final String PARTIEL = "PARTIEL";
	public static final String EXPIRE = "EXPIRE";
	public static final String REVOQUE = "REVOQUE";
	public static final String DROIT_MANQUANT = "DROIT_MANQUANT";

	@Id
	@Column(name = "code", nullable = false, length = 100)
	private String code;

	@Column(name = "libelle", nullable = false, length = 100)
	private String libelle;
}
