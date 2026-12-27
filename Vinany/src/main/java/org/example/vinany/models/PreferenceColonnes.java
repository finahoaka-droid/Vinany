package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.List;

/** Colonnes choisies par un compte pour une liste ou une fiche. Sans ligne, les valeurs par défaut s'appliquent. */
@Setter
@Getter
@Entity
@Table(name = "preference_colonnes")
public class PreferenceColonnes {

	@EmbeddedId
	private PreferenceColonnesId id;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "colonnes", nullable = false)
	private List<String> colonnes;

	@Column(name = "date_modification", nullable = false)
	private OffsetDateTime dateModification;
}
