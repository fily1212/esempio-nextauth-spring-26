package com.devnotes.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Trasforma le eccezioni in risposte JSON uniformi.
 *
 * PERCHÉ centralizzare:
 * Senza @RestControllerAdvice ogni controller dovrebbe fare try/catch.
 * Centralizzando si garantisce un formato consistente per il client (Auth.js
 * e i Server Component si aspettano sempre lo stesso schema d'errore).
 *
 * PERCHÉ messaggi generici per BadCredentials:
 * "Email o password errata" è preferibile a "Utente inesistente": evita
 * user-enumeration tramite il messaggio di errore.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(fe ->
                fields.put(fe.getField(), fe.getDefaultMessage())
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body("Validation failed", fields));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(body("Email o password non valide", null));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleAuth(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(body("Authentication failed", null));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(body("Insufficient role", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        // Non rivelare lo stacktrace al client: dettagli interni → log,
        // messaggio generico → response.
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(body("Errore interno del server", null));
    }

    private Map<String, Object> body(String message, Object details) {
        Map<String, Object> b = new HashMap<>();
        b.put("timestamp", OffsetDateTime.now().toString());
        b.put("message", message);
        if (details != null) b.put("details", details);
        return b;
    }
}
