package com.groupeisi.tprest.dto;

import com.groupeisi.tprest.validation.Normalizer;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Identifiants de connexion")
public record LoginRequest(
        @Schema(example = "awa.diop@example.com")
        @NotBlank(message = ValidationMessages.EMAIL_REQUIRED)
        String email,

        @Schema(example = "MotDePasseFictif1")
        @NotNull(message = ValidationMessages.PASSWORD_REQUIRED)
        String password) {

    public LoginRequest {
        email = Normalizer.email(email);
    }

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
