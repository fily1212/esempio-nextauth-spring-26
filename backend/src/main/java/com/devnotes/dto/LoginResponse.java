package com.devnotes.dto;

import java.util.List;

/**
 * Risposta di login.
 *
 * PERCHÉ ritorniamo anche email/roles oltre al token:
 * Auth.js userà queste info per popolare la sessione lato Next.js senza
 * dover decodificare il JWT (che resta opaco al frontend, riducendo
 * l'accoppiamento sul formato dei claim).
 */
public record LoginResponse(
        String token,
        Long userId,
        String email,
        List<String> roles,
        long expiresInMs
) {}
