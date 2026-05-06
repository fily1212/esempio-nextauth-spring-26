package com.devnotes.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filtro che valida il bearer token su OGNI richiesta e popola il SecurityContext.
 *
 * PERCHÉ OncePerRequestFilter:
 * In presenza di forward/dispatch interni il filtro Servlet potrebbe essere
 * eseguito più volte. OncePerRequestFilter garantisce un'unica esecuzione,
 * evitando di fare parsing JWT ripetuto.
 *
 * PERCHÉ NON svuotiamo il SecurityContext qui in caso di token mancante:
 * un endpoint potrebbe essere pubblico. Lasciamo che la SecurityFilterChain
 * decida se richiedere autenticazione tramite le rules .authorizeHttpRequests().
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader(HEADER);
        if (header == null || !header.startsWith(PREFIX)) {
            chain.doFilter(request, response);
            return;
        }

        // .substring(7) corrisponde a rimuovere "Bearer ". Hardcoded vs costante:
        // PREFIX.length() rende auto-coerente se cambiamo il prefisso.
        String token = header.substring(PREFIX.length()).trim();

        try {
            Claims claims = jwtService.parseAndValidate(token);

            Long userId = jwtService.extractUserId(claims);
            String email = jwtService.extractEmail(claims);
            List<String> roles = jwtService.extractRoles(claims);

            // Costruiamo il principal direttamente dai claims, SENZA andare a DB:
            // questo è il valore principale dei JWT — autenticazione stateless.
            // Il trade-off: revocare un token prima della scadenza richiede
            // una blocklist (non implementata qui).
            AppUserPrincipal principal = new AppUserPrincipal(
                    userId,
                    email,
                    "", // password non serve per richieste già autenticate
                    true,
                    roles.stream().map(SimpleGrantedAuthority::new).toList()
            );

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (JwtException ex) {
            // Token presente ma invalido: NON popoliamo il contesto.
            // L'endpoint deciderà: se è protetto, AuthenticationEntryPoint
            // risponderà 401; se è pubblico, la richiesta passa.
            log.debug("JWT non valido: {}", ex.getMessage());
            SecurityContextHolder.clearContext();
        }

        chain.doFilter(request, response);
    }
}
