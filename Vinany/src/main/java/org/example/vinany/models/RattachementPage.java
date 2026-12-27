package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Lien entre un compte Vinany et une page Facebook. Deux comptes peuvent rattacher la même page. */
@Setter
@Getter
@Entity
@Table(name = "rattachement_page")
public class RattachementPage {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false)
	private UUID id;

	@Column(name = "utilisateur_id", nullable = false, updatable = false)
	private UUID utilisateurId;

	@Column(name = "fb_page_id", nullable = false, updatable = false, length = 64)
	private String fbPageId;

	@Column(name = "nom_officiel", length = 255)
	private String nomOfficiel;

	@Column(name = "alias", length = 255)
	private String alias;

	@Column(name = "type_code", nullable = false, length = 100)
	private String typeCode = TypeRattachement.NON_ENREGISTREE;

	@Column(name = "date_creation", nullable = false, updatable = false)
	private OffsetDateTime dateCreation = OffsetDateTime.now();

	@Column(name = "date_derniere_utilisation")
	private OffsetDateTime dateDerniereUtilisation;

	@Version
	@Column(name = "version_modification", nullable = false)
	private Integer versionModification;
}
