package com.devnotes.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Ruolo assegnabile agli utenti (RBAC).
 *
 * PERCHÉ un'entity dedicata invece di un enum:
 * Un enum costringe a un release del backend per aggiungere/rimuovere ruoli.
 * Una tabella consente di gestire i ruoli a runtime (anche da un eventuale
 * pannello admin) e di mantenere consistenza referenziale lato DB.
 */
@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Convenzione Spring Security: prefisso "ROLE_". hasRole('ADMIN') cerca
     * letteralmente "ROLE_ADMIN" tra le authorities.
     */
    @Column(nullable = false, unique = true, length = 50)
    private String name;
}
