package com.devnotes.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/**
 * Appunto creato da un utente.
 *
 * PERCHÉ relazione @ManyToOne lato Note e non @OneToMany lato User:
 * la "owning side" sta dove vive la foreign key (notes.user_id).
 * Mappare la collezione note in User come @OneToMany sarebbe possibile,
 * ma per le query di lettura preferiamo NoteRepository.findByUserId che
 * non richiede il caricamento dell'aggregato User.
 */
@Entity
@Table(name = "notes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * LAZY: la User non serve quando restituiamo le note all'utente
     * (che è già autenticato). Caricarla EAGER causerebbe JOIN inutili.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }
}
