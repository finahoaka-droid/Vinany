package org.example.vinany.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

/** Table de référence, remplie par les scripts SQL et seulement lue par l'application. */
@Getter
@Entity
@Table(name = "permission_meta")
public class PermissionMeta {

	@Id
	@Column(name = "code", nullable = false, length = 100)
	private String code;

	@Column(name = "libelle", nullable = false, length = 100)
	private String libelle;

	@Column(name = "ordre", nullable = false)
	private short ordre;
}
