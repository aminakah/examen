package com.groupeisi.tprest.unit;

import com.groupeisi.tprest.security.JwtProperties;
import com.groupeisi.tprest.security.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");

    private static byte[] randomKey(int bytes) {
        byte[] key = new byte[bytes];
        new SecureRandom().nextBytes(key);
        return key;
    }

    private static JwtService service(byte[] key, Instant now) {
        return new JwtService(new JwtProperties(Base64.getEncoder().encodeToString(key), 900),
                Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void generatedTokenContainsSubjectIatAndExpOnly() {
        byte[] key = randomKey(32);
        String token = service(key, NOW).generateToken(42L);
        var claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(key))
                .clock(() -> Date.from(NOW)).build().parseSignedClaims(token);
        assertThat(claims.getHeader().getAlgorithm()).isEqualTo("HS256");
        assertThat(claims.getPayload().getSubject()).isEqualTo("42");
        assertThat(claims.getPayload().getIssuedAt().toInstant()).isEqualTo(NOW);
        assertThat(claims.getPayload().getExpiration().toInstant()).isEqualTo(NOW.plusSeconds(900));
        assertThat(claims.getPayload().keySet()).containsExactlyInAnyOrder("sub", "iat", "exp");
        assertThat(service(key, NOW).extractUserId(token)).isEqualTo(42L);
    }

    @Test
    void expiredTokenIsRejected() {
        byte[] key = randomKey(32);
        String token = service(key, NOW).generateToken(1L);
        assertThatThrownBy(() -> service(key, NOW.plusSeconds(901)).extractUserId(token))
                .isInstanceOf(ExpiredJwtException.class);
        assertThat(service(key, NOW.plusSeconds(899)).extractUserId(token)).isEqualTo(1L);
    }

    @Test
    void tamperedTokenIsRejected() {
        byte[] key = randomKey(32);
        JwtService jwt = service(key, NOW);
        String token = jwt.generateToken(1L);
        String[] parts = token.split("\\.");
        String forgedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"2\",\"iat\":1795600000,\"exp\":4102444800}".getBytes(StandardCharsets.UTF_8));
        String tampered = parts[0] + "." + forgedPayload + "." + parts[2];
        assertThatThrownBy(() -> jwt.extractUserId(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void unsignedTokenIsRejected() {
        JwtService jwt = service(randomKey(32), NOW);
        String unsigned = Jwts.builder().subject("1").issuedAt(Date.from(NOW))
                .expiration(Date.from(NOW.plusSeconds(900))).compact();
        assertThatThrownBy(() -> jwt.extractUserId(unsigned)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherKeyOrAlgorithmIsRejected() {
        byte[] key = randomKey(64);
        JwtService jwt = service(key, NOW);
        String otherKey = service(randomKey(32), NOW).generateToken(1L);
        assertThatThrownBy(() -> jwt.extractUserId(otherKey)).isInstanceOf(JwtException.class);
        String hs512 = Jwts.builder().subject("1").issuedAt(Date.from(NOW)).expiration(Date.from(NOW.plusSeconds(900)))
                .signWith(Keys.hmacShaKeyFor(key), Jwts.SIG.HS512).compact();
        assertThatThrownBy(() -> jwt.extractUserId(hs512)).isInstanceOf(JwtException.class);
    }

    @Test
    void malformedTokenIsRejected() {
        JwtService jwt = service(randomKey(32), NOW);
        assertThatThrownBy(() -> jwt.extractUserId("pas.un.jwt")).isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> jwt.extractUserId("abc")).isInstanceOf(JwtException.class);
    }

    @Test
    void keyShorterThan32BytesPreventsStartup() {
        String phrase = Base64.getEncoder().encodeToString("phrase-trop-courte".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> new JwtService(new JwtProperties(phrase, 900), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("32 octets");
        assertThatThrownBy(() -> new JwtService(new JwtProperties("%%%pas-base64%%%", 900), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Base64");
    }
}
