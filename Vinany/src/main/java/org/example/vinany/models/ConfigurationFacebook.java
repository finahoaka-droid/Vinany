package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Ancienne configuration unique, avec un jeton en clair. Lue seulement pour reprendre ce jeton
 * dans acces_facebook, puis effacée. Aucune écriture ne doit y être ajoutée.
 */
@Setter
@Getter
@Entity
@Table(name = "configuration_facebook")
public class ConfigurationFacebook {

	public static final int ID_UNIQUE = 1;

	@Id
	@Column(name = "id", nullable = false)
	private Integer id = ID_UNIQUE;

	@Column(name = "page_id", nullable = false, length = 64)
	private String pageId;

	@Column(name = "nom_page", length = 255)
	private String nomPage;

	@Column(name = "access_token", nullable = false, columnDefinition = "TEXT")
	private String accessToken;

	@Column(name = "date_modification", nullable = false)
	private java.time.LocalDateTime dateModification;
}
