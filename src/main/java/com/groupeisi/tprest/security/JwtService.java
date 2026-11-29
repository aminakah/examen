package com.groupeisi.tprest.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

/**
 * Émission et vérification des JWT HS256.
 * Sujet = identifiant stable de l'utilisateur ; claims iat et exp. Aucun secret dans le token.
 */
@Service
public class JwtService {

    public static final int MIN_KEY_BYTES = 32;
    private static final String EXPECTED_ALG = "HS256";

    private final SecretKey key;
    private final long ttlSeconds;
    private final Clock clock;

    public JwtService(JwtProperties properties, Clock clock) {
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(properties.secretBase64().strip());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("JWT_SECRET_BASE64 n'est pas une valeur Base64 valide", e);
        }
        if (decoded.length < MIN_KEY_BYTES) {
            throw new IllegalStateException("JWT_SECRET_BASE64 doit contenir au moins " + MIN_KEY_BYTES
                    + " octets après décodage (actuellement " + decoded.length + ")");
        }
        this.key = Keys.hmacShaKeyFor(decoded);
        this.ttlSeconds = properties.ttlSeconds();
        this.clock = clock;
    }

    public String generateToken(Long userId) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Vérifie signature, algorithme et expiration puis retourne l'identifiant du sujet.
     * Les tokens non signés (alg=none) sont refusés par parseSignedClaims.
     *
     * @throws JwtException si le token est invalide, altéré, non signé, mal formé ou expiré
     */
    public Long extractUserId(String token) {
        Jws<Claims> jws = Jwts.parser()
                .verifyWith(key)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token);
        if (!EXPECTED_ALG.equals(jws.getHeader().getAlgorithm())) {
            throw new JwtException("Algorithme non autorisé");
        }
        Claims claims = jws.getPayload();
        if (claims.getExpiration() == null || claims.getSubject() == null) {
            throw new JwtException("Claims obligatoires manquants");
        }
        try {
            return Long.valueOf(claims.getSubject());
        } catch (NumberFormatException e) {
            throw new JwtException("Sujet invalide");
        }
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }
}
