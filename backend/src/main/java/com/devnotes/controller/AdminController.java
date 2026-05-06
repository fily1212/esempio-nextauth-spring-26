package com.devnotes.controller;

import com.devnotes.dto.NoteDto;
import com.devnotes.service.NoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoint riservati all'admin.
 *
 * PERCHÉ @PreAuthorize sul metodo invece di matchers in SecurityConfig:
 * tenere la regola accanto al codice protetto rende esplicito al lettore
 * il vincolo di autorizzazione e riduce il rischio che una nuova rotta
 * venga aggiunta dimenticando la matcher centralizzata.
 *
 * hasRole('ADMIN') equivale a hasAuthority('ROLE_ADMIN'): Spring aggiunge
 * automaticamente il prefisso "ROLE_".
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final NoteService noteService;

    @GetMapping("/notes")
    @PreAuthorize("hasRole('ADMIN')")
    public List<NoteDto> allNotes() {
        return noteService.listAll();
    }
}
