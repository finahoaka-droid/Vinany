package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Jeton chiffré d'une page enregistrée. Ne jamais renvoyer cette entité dans l'API. */
@Setter
@Getter
@Entity
@Table(name = "acces_facebook")
public class AccesFacebook {

	@Id
	@Column(name = "rattachement_id", nullable = false)
	private UUID rattachementId;

	@Column(name = "jeton_chiffre", nullable = false)
	private byte[] jetonChiffre;

	@Column(name = "nonce", nullable = false)
	private byte[] nonce;

	@Column(name = "version_cle", nullable = false, length = 50)
	private String versionCle;

	@Column(name = "date_expiration")
	private OffsetDateTime dateExpiration;

	@Column(name = "date_controle")
	private OffsetDateTime dateControle;

	@Column(name = "etat_code", nullable = false, length = 100)
	private String etatCode;

	@Column(name = "code_erreur", length = 100)
	private String codeErreur;
}
