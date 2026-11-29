package com.groupeisi.tprest.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Jeton d'accès émis à la connexion")
public record LoginResponse(
        @Schema(example = "eyJhbGciOiJIUzI1NiJ9.<payload>.<signature>") String accessToken,
        @Schema(example = "Bearer") String tokenType,
        @Schema(example = "900", description = "Durée de validité en secondes") long expiresIn) {

    public static LoginResponse bearer(String token, long expiresIn) {
        return new LoginResponse(token, "Bearer", expiresIn);
    }

    @Override
    public String toString() {
        return "LoginResponse[tokenType=" + tokenType + ", expiresIn=" + expiresIn + "]";
    }
}
