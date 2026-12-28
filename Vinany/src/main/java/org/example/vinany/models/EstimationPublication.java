package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Estimation figée d'une publication à un moment donné, comparée ensuite à son résultat réel. */
@Getter
@Setter
@Entity
@Table(name = "estimations_publication")
public class EstimationPublication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "fb_post_id", nullable = false)
    private String fbPostId;

    /** 0 : avec les seules informations connues avant la publication. */
    @Column(name = "moment_heures", nullable = false)
    private Integer momentHeures;

    @Column(name = "variable_cible", nullable = false)
    private String variableCible;

    @Column(name = "classe", nullable = false)
    private String classe;

    /** Tranche de la classe estimée, ex. « 52 à 169 réactions ». */
    @Column(name = "tranche")
    private String tranche;

    @Column(name = "probabilite", nullable = false)
    private Double probabilite;

    @Column(name = "fiabilite")
    private String fiabilite;

    /** Valeur maximale de la classe faible. */
    @Column(name = "seuil_bas", nullable = false)
    private Long seuilBas;

    /** Valeur maximale de la classe moyen, {@code null} pour un modèle à deux classes. */
    @Column(name = "seuil_haut")
    private Long seuilHaut;

    @Column(name = "modele_id")
    private Integer modeleId;

    @Column(name = "date_estimation", nullable = false)
    private LocalDateTime dateEstimation;
}
