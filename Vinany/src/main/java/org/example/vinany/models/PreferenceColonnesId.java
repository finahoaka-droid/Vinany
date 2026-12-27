package org.example.vinany.models;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

@Getter
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class PreferenceColonnesId implements Serializable {

	private static final long serialVersionUID = 1L;

	@Column(name = "utilisateur_id", nullable = false)
	private UUID utilisateurId;

	@Column(name = "entite_code", nullable = false, length = 100)
	private String entiteCode;

	@Column(name = "vue_code", nullable = false, length = 100)
	private String vueCode;
}
