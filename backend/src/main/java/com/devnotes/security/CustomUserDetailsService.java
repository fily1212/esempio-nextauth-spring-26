package com.devnotes.security;

import com.devnotes.entity.User;
import com.devnotes.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adapter tra l'entity User di dominio e UserDetails di Spring Security.
 *
 * PERCHÉ separare in un adapter:
 * Spring Security ragiona su UserDetails. Mantenere l'entity User libera
 * da questa interfaccia evita accoppiamenti del modello di dominio col
 * framework e permette di esporre internamente l'id (essenziale per il JWT).
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                // PERCHÉ messaggio generico "Bad credentials" lato controller:
                // distinguere "utente non esiste" da "password sbagliata"
                // costituirebbe user-enumeration. Qui rilanciamo l'eccezione
                // standard di Spring Security che verrà tradotta a livello
                // del provider in BadCredentialsException.
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        Set<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(r -> new SimpleGrantedAuthority(r.getName()))
                .collect(Collectors.toSet());

        return new AppUserPrincipal(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                user.isEnabled(),
                authorities
        );
    }
}
