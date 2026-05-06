package com.devnotes.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;

/**
 * UserDetails arricchito con l'id numerico dell'utente.
 *
 * PERCHÉ portare l'id nel principal:
 * Le query "GET /api/notes" devono filtrare per user_id. Senza l'id nel
 * principal saremmo costretti a un round-trip al DB ad ogni richiesta
 * autenticata per ricavarlo dall'email. Inoltre, l'id viene messo nel
 * subject del JWT: tenerlo qui mantiene l'allineamento.
 */
@Getter
public class AppUserPrincipal implements UserDetails {

    private final Long id;
    private final String username;
    private final String password;
    private final boolean enabled;
    private final Collection<? extends GrantedAuthority> authorities;

    public AppUserPrincipal(Long id, String username, String password,
                            boolean enabled,
                            Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.enabled = enabled;
        this.authorities = authorities;
    }

    @Override public boolean isAccountNonExpired()     { return true; }
    @Override public boolean isAccountNonLocked()      { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
}
