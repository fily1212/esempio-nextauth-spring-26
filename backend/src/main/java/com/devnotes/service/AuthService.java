package com.devnotes.service;

import com.devnotes.dto.LoginRequest;
import com.devnotes.dto.LoginResponse;
import com.devnotes.security.AppUserPrincipal;
import com.devnotes.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Coordina autenticazione e generazione token.
 *
 * PERCHÉ delegare ad AuthenticationManager invece di confrontare la password
 * "a mano":
 * AuthenticationManager applica la policy completa (PasswordEncoder,
 * UserDetailsService, account locked/disabled, hooks, eventi) e gestisce
 * in modo uniforme i fallimenti, sollevando BadCredentialsException che
 * il GlobalExceptionHandler traduce in 401.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Value("${app.jwt.expiration-ms}")
    private long expirationMs;

    public LoginResponse login(LoginRequest req) {
        Authentication authResult = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email(), req.password())
        );
        // Se siamo qui, le credenziali sono valide. Estraiamo il principal
        // arricchito (con id) per metterlo nel JWT.
        AppUserPrincipal principal = (AppUserPrincipal) authResult.getPrincipal();

        List<String> roles = principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        String token = jwtService.generateToken(principal.getId(), principal.getUsername(), roles);

        return new LoginResponse(
                token,
                principal.getId(),
                principal.getUsername(),
                roles,
                expirationMs
        );
    }
}
