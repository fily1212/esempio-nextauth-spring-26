package com.devnotes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload per la creazione di una nota.
 *
 * PERCHÉ NON contiene userId:
 * L'identità del creatore viene letta dal SecurityContext (token JWT),
 * non dal body. Fidarsi del body permetterebbe a un utente autenticato
 * di creare note "a nome di altri" — IDOR (Insecure Direct Object Reference).
 */
public record CreateNoteRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 10_000) String content
) {}
