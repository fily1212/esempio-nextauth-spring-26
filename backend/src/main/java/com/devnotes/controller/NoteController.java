package com.devnotes.controller;

import com.devnotes.dto.CreateNoteRequest;
import com.devnotes.dto.NoteDto;
import com.devnotes.security.AppUserPrincipal;
import com.devnotes.service.NoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoint delle note dell'utente autenticato.
 *
 * PERCHÉ usiamo @AuthenticationPrincipal per estrarre l'id:
 * Spring inietta direttamente il principal popolato dal JwtAuthenticationFilter.
 * Niente lettura manuale di header o di SecurityContextHolder nel controller:
 * meno boilerplate, meno errori.
 */
@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteService noteService;

    @GetMapping
    public List<NoteDto> myNotes(@AuthenticationPrincipal AppUserPrincipal principal) {
        // L'id arriva dal token verificato → mai dal client.
        return noteService.listForUser(principal.getId());
    }

    @PostMapping
    public ResponseEntity<NoteDto> create(@AuthenticationPrincipal AppUserPrincipal principal,
                                          @Valid @RequestBody CreateNoteRequest req) {
        NoteDto created = noteService.create(principal.getId(), req);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
