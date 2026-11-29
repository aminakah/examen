package com.groupeisi.tprest.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration JWT externalisée (JWT_SECRET_BASE64, JWT_TTL_SECONDS).
 * Sans valeur, l'application refuse de démarrer.
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank(message = "JWT_SECRET_BASE64 doit être défini") String secretBase64,
        @Positive(message = "JWT_TTL_SECONDS doit être strictement positif") long ttlSeconds) {

    @Override
    public String toString() {
        return "JwtProperties[secretBase64=***, ttlSeconds=" + ttlSeconds + "]";
    }
}
