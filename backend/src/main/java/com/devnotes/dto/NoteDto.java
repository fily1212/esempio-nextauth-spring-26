package com.devnotes.dto;

import com.devnotes.entity.Note;

import java.time.OffsetDateTime;

/**
 * Proiezione esposta dalla API.
 *
 * PERCHÉ un DTO e non l'entity nuda:
 *  - L'entity contiene relazioni JPA (User) che, se serializzate, scatenano
 *    LazyInitializationException o cicli infiniti.
 *  - Disaccoppia il modello persistente dal contratto API: si può evolvere
 *    il DB senza rompere i client.
 */
public record NoteDto(
        Long id,
        Long userId,
        String authorEmail,
        String title,
        String content,
        OffsetDateTime createdAt
) {
    public static NoteDto from(Note note) {
        return new NoteDto(
                note.getId(),
                note.getUser().getId(),
                note.getUser().getEmail(),
                note.getTitle(),
                note.getContent(),
                note.getCreatedAt()
        );
    }
}
