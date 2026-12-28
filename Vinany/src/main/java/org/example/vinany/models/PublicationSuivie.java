package org.example.vinany.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Publication récente affichée dans le suivi, avant même d'être assez ancienne pour la collecte. */
@Getter
@Setter
@Entity
@Table(name = "publications_suivies")
public class PublicationSuivie {

    @Id
    @Column(name = "fb_post_id", nullable = false)
    private String fbPostId;

    /** UTC, comme dans les données collectées. */
    @Column(name = "date_publication", nullable = false)
    private LocalDateTime datePublication;

    @Column(name = "type_post")
    private String typePost;

    @Column(name = "message")
    private String message;

    @Column(name = "date_ajout", nullable = false)
    private LocalDateTime dateAjout;
}
