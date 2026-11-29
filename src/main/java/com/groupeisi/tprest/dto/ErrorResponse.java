package com.groupeisi.tprest.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

/** Format commun de toutes les erreurs (contrôleurs et Spring Security). */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Erreur", example = "{\"status\":400,\"message\":\"Données invalides\","
        + "\"errors\":{\"price\":\"Le prix doit être strictement positif\"},"
        + "\"path\":\"/api/products\",\"timestamp\":\"2026-11-25T10:00:00Z\"}")
public record ErrorResponse(
        int status,
        String message,
        Map<String, String> errors,
        String path,
        Instant timestamp) {

    public static ErrorResponse of(int status, String message, String path) {
        return new ErrorResponse(status, message, null, path, Instant.now());
    }

    public static ErrorResponse of(int status, String message, Map<String, String> errors, String path) {
        return new ErrorResponse(status, message, errors == null || errors.isEmpty() ? null : errors, path, Instant.now());
    }
}
