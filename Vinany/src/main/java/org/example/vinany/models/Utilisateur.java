package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Compte Vinany. L'empreinte du mot de passe est absente tant qu'aucun mot de passe n'a été défini.
 * Ne pas renvoyer cette entité dans l'API : utiliser CompteInfo.
 */
@Setter
@Getter
@Entity
@Table(name = "utilisateur")
public class Utilisateur {

	public static final String ACTIF = "ACTIF";

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false)
	private UUID id;

	@Column(name = "identifiant", nullable = false, unique = true, length = 100)
	private String identifiant;

	@Column(name = "empreinte_mot_de_passe", columnDefinition = "TEXT")
	private String empreinteMotDePasse;

	@Column(name = "statut_code", nullable = false, length = 100)
	private String statutCode = ACTIF;

	/** Augmente à chaque changement de mot de passe : les sessions ouvertes avant sont refusées. */
	@Column(name = "version_securite", nullable = false)
	private int versionSecurite = 1;

	@Column(name = "mot_de_passe_a_changer", nullable = false)
	private boolean motDePasseAChanger;

	@Column(name = "date_creation", nullable = false, updatable = false)
	private OffsetDateTime dateCreation = OffsetDateTime.now();

	@Column(name = "date_derniere_connexion")
	private OffsetDateTime dateDerniereConnexion;

	public boolean estActif() {
		return ACTIF.equals(statutCode);
	}
}
