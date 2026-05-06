package com.devnotes.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Utente applicativo.
 *
 * PERCHÉ NON implementiamo direttamente UserDetails di Spring Security:
 * mantenere l'entity di dominio "pulita" da dipendenze framework rispetta
 * il principio di separation of concerns. L'adapter avviene in
 * CustomUserDetailsService che incapsula User in un UserDetails.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    /**
     * Memorizza l'hash bcrypt della password — MAI il valore in chiaro.
     * Mappato a snake_case per allineamento con init.sql.
     */
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name")
    private String fullName;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /**
     * EAGER fetch dei ruoli: sono pochi (1–2) e servono SEMPRE per il
     * filtro di sicurezza. Caricarli LAZY rischierebbe LazyInitializationException
     * fuori dal contesto transazionale dell'autenticazione.
     */
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    @Builder.Default
    private Set<Role> roles = new HashSet<>();

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }
}
