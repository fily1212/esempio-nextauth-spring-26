package com.devnotes.service;

import com.devnotes.dto.CreateNoteRequest;
import com.devnotes.dto.NoteDto;
import com.devnotes.entity.Note;
import com.devnotes.entity.User;
import com.devnotes.repository.NoteRepository;
import com.devnotes.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Logica delle note.
 *
 * PERCHÉ il service riceve userId (non l'intera identità):
 * mantenere il service agnostico rispetto a Spring Security lo rende
 * facilmente testabile in unit test e riutilizzabile (es. da un job batch).
 * Il controller estrae userId dal SecurityContext e lo passa esplicitamente.
 */
@Service
@RequiredArgsConstructor
public class NoteService {

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<NoteDto> listForUser(Long userId) {
        return noteRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(NoteDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NoteDto> listAll() {
        return noteRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(NoteDto::from)
                .toList();
    }

    @Transactional
    public NoteDto create(Long userId, CreateNoteRequest req) {
        // getReferenceById evita la SELECT preliminare: ci serve solo la FK.
        // Se l'utente non esistesse il successivo INSERT fallirebbe per FK,
        // ma in questo flusso lo userId arriva dal JWT validato → è coerente.
        User userRef = userRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("User missing"));

        Note saved = noteRepository.save(Note.builder()
                .user(userRef)
                .title(req.title())
                .content(req.content())
                .build());

        return NoteDto.from(saved);
    }
}
