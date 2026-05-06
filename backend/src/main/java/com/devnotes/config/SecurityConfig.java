package com.devnotes.config;

import com.devnotes.security.JwtAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Configurazione di sicurezza centrale.
 *
 * Scelte chiave (DIDATTICA):
 *  - Stateless (SessionCreationPolicy.STATELESS): nessuna sessione lato server,
 *    autenticazione via JWT bearer su ogni richiesta. Adatto a SPA/API.
 *  - CSRF disabilitato: CSRF è un attacco contro browser che inviano cookie di
 *    sessione automaticamente. Senza cookie di sessione e con bearer header
 *    (che il browser NON invia in automatico cross-site) il rischio non si
 *    applica. Su API stateless con bearer è la prassi.
 *  - CORS configurato esplicitamente: il browser lo imporrà alle richieste
 *    cross-origin del frontend Next.js verso 8080.
 *  - @EnableMethodSecurity: abilita @PreAuthorize/@PostAuthorize per
 *    autorizzazione granulare a livello metodo (vedi AdminController).
 *  - Filter API NON deprecate (Spring Security 6.x): lambda DSL, niente
 *    WebSecurityConfigurerAdapter.
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final UserDetailsService userDetailsService;

    @Value("${app.cors.allowed-origins}")
    private String allowedOriginsCsv;

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt cost di default (10) è un buon trade-off CPU/sicurezza nel 2026.
        // Per ambienti molto sensibili si valuta argon2/scrypt.
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(encoder);
        // hideUserNotFoundExceptions=true (default) traduce UsernameNotFound
        // in BadCredentials, prevenendo user-enumeration via timing/messaggi.
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration cfg) throws Exception {
        return cfg.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(Arrays.stream(allowedOriginsCsv.split(",")).map(String::trim).toList());
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        // setAllowCredentials(true) sarebbe necessario solo se mandassimo cookie.
        // Bearer header non richiede credentials → meno superficie d'attacco.
        cfg.setAllowCredentials(false);
        cfg.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource src = new UrlBasedCorsConfigurationSource();
        src.registerCorsConfiguration("/**", cfg);
        return src;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                    // Endpoint di autenticazione: aperti per definizione.
                    .requestMatchers("/api/auth/**").permitAll()
                    // Preflight CORS deve passare senza autenticazione.
                    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                    // Health/error endpoint pubblici per liveness probes.
                    .requestMatchers("/actuator/health", "/error").permitAll()
                    // Tutto il resto richiede autenticazione.
                    .anyRequest().authenticated()
            )
            // Risposte JSON pulite invece dell'HTML di errore di default:
            // il frontend fa sempre fetch JSON, l'HTML genererebbe parse error.
            .exceptionHandling(eh -> eh
                    .authenticationEntryPoint((req, res, ex) -> {
                        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                        mapper.writeValue(res.getOutputStream(),
                                Map.of("error", "Unauthorized",
                                       "message", "Authentication required"));
                    })
                    .accessDeniedHandler((req, res, ex) -> {
                        res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                        mapper.writeValue(res.getOutputStream(),
                                Map.of("error", "Forbidden",
                                       "message", "Insufficient role"));
                    })
            )
            // Il filter JWT va PRIMA di UsernamePasswordAuthenticationFilter:
            // così le richieste con bearer valido arrivano già autenticate
            // alla catena di autorizzazione.
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
