package com.devnotes.repository;

import com.devnotes.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Lookup per email, usato dal flow di autenticazione.
     * Ritorna Optional per forzare il chiamante a gestire l'assenza
     * (evita NPE silenziosi).
     */
    Optional<User> findByEmail(String email);
}
