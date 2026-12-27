package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;

/** Table de référence, remplie par les scripts SQL et seulement lue par l'application. */
@Getter
@Entity
@Table(name = "etat_acces")
public class EtatAcces {

	/** Identité confirmée. Droits et échéance ne sont pas vérifiables sans l'application Meta émettrice. */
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
