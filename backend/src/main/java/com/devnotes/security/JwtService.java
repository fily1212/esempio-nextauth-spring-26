package com.devnotes.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Genera e valida JSON Web Token firmati HS256.
 *
 * PERCHÉ HS256 (HMAC) e non RS256 (RSA):
 * HS256 è simmetrico — frontend e backend condividerebbero il segreto se
 * il frontend dovesse verificare il token. Nel nostro design SOLO il backend
 * firma e verifica: il frontend (Auth.js) tratta il JWT come opaque bearer.
 * Per scenari multi-servizio (microservizi che validano localmente) si
 * preferirebbe RS256 con chiave pubblica distribuita.
 *
 * PERCHÉ mettiamo nel token solo subject (userId), email, roles:
 * Il principio least-privilege vale anche per i claim. Niente PII non
 * necessaria, niente dati che cambiano spesso (verrebbero a scadenza
 * solo col token). Aggiornare un ruolo richiede comunque un nuovo login.
 */
@Service
public class JwtService {

    private static final String CLAIM_ROLES = "roles";
    private static final String CLAIM_EMAIL = "email";

    @Value("${app.jwt.secret}")
    private String secretRaw;

    @Value("${app.jwt.expiration-ms}")
    private long expirationMs;

    @Value("${app.jwt.issuer}")
    private String issuer;

    private SecretKey signingKey;

    @PostConstruct
    void init() {
        // Keys.hmacShaKeyFor richiede >= 32 byte per HS256. Il fail-fast qui
        // è preferibile a scoprire il problema alla prima richiesta in prod.
        byte[] keyBytes = secretRaw.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret deve essere lungo almeno 256 bit (32 byte ASCII)");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Genera un token con userId nel subject, email e ruoli come claim
     * custom, scadenza configurabile.
     */
    public String generateToken(Long userId, String email, List<String> roles) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(userId))
                .claims(Map.of(
                        CLAIM_EMAIL, email,
                        CLAIM_ROLES, roles
                ))
                .issuedAt(now)
                .expiration(exp)
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Valida la firma e la scadenza, ritorna i Claims.
     * Solleva JwtException su qualsiasi anomalia (firma errata, expired,
     * malformed, unsupported, ...): il filter lo intercetta e risponde 401.
     */
    public Claims parseAndValidate(String token) throws JwtException {
        Jws<Claims> jws = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(issuer) // protezione extra: rigetta token
                                       // emessi da altri sistemi anche se la
                                       // chiave fosse condivisa per errore.
                .build()
                .parseSignedClaims(token);
        return jws.getPayload();
    }

    public Long extractUserId(Claims claims) {
        return Long.parseLong(claims.getSubject());
    }

    public String extractEmail(Claims claims) {
        return claims.get(CLAIM_EMAIL, String.class);
    }

    @SuppressWarnings("unchecked")
    public List<String> extractRoles(Claims claims) {
        Object raw = claims.get(CLAIM_ROLES);
        return raw instanceof List<?> list ? (List<String>) list : List.of();
    }
}
