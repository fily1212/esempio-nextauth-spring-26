package com.devnotes.repository;

import com.devnotes.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long> {

    /**
     * PERCHÉ findByUserId e non findByUser:
     * Evita di caricare l'aggregato User quando ci basta la FK. Spring Data
     * traduce questo metodo in "WHERE user_id = ?" sfruttando l'indice
     * idx_notes_user_id definito in init.sql.
     *
     * Ordinamento desc per data: la UI vuole sempre la nota più recente in cima.
     */
    List<Note> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Note> findAllByOrderByCreatedAtDesc();
}
