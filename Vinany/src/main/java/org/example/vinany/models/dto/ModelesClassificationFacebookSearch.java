package org.example.vinany.models.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class ModelesClassificationFacebookSearch {

	private Integer id;

	private String nomModele;
	private String variableCible;
	private Double accuracy;
	private Double accuracyMin;
	private Double accuracyMax;

	private java.time.LocalDateTime dateEntrainement;
	private java.time.LocalDateTime dateEntrainementMin;
	private java.time.LocalDateTime dateEntrainementMax;

	private byte[] modeleBinaire;

}

