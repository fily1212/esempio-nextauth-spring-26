package com.devnotes.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Payload del login.
 *
 * PERCHÉ record: immutabile, conciso, generato dal compiler.
 * PERCHÉ Bean Validation: blocca payload malformati ai bordi del sistema,
 * prima di toccare il DB / l'AuthenticationManager.
 */
public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
) {}
