package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Mesures d'une publication à un âge donné. Une mesure inconnue reste {@code null}, jamais 0. */
@Getter
@Setter
@Entity
@Table(name = "mesures_publication")
public class MesurePublication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "fb_post_id", nullable = false)
    private String fbPostId;

    @Column(name = "age_heures", nullable = false)
    private Integer ageHeures;

    /** Commentaires reçus avant cet âge, d'après leur date. */
    @Column(name = "commentaires")
    private Integer commentaires;

    /** Réactions lues à cet âge. Meta ne donne pas leur date : inconnues si le relevé n'a pas eu lieu à temps. */
    @Column(name = "reactions")
    private Double reactions;

    /** Vues lues à cet âge, avec la même limite que les réactions. */
    @Column(name = "vues")
    private Double vues;

    @Column(name = "date_mesure", nullable = false)
    private LocalDateTime dateMesure;
}
