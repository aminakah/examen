package com.groupeisi.tprest.dto;

import com.groupeisi.tprest.validation.Normalizer;
import com.groupeisi.tprest.validation.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import static com.groupeisi.tprest.dto.ValidationMessages.*;

/**
 * Inscription publique. Aucun champ "role" : sa présence est refusée (400) car les champs
 * inconnus sont rejetés (spring.jackson.deserialization.fail-on-unknown-properties=true).
 */
@Schema(description = "Inscription d'un compte USER")
public record RegisterRequest(
        @Schema(example = "Awa Diop", minLength = 2, maxLength = 100)
        @NotBlank(message = NAME_REQUIRED) @Size(min = 2, max = 100, message = NAME_SIZE)
        String name,

        @Schema(example = "awa.diop@example.com", maxLength = 254)
        @NotBlank(message = EMAIL_REQUIRED) @Email(regexp = EMAIL_REGEXP, message = EMAIL_FORMAT)
        @Size(max = 254, message = EMAIL_SIZE)
        String email,

        @Schema(example = "MotDePasseFictif1", minLength = 8, maxLength = 72)
        @NotNull(message = PASSWORD_REQUIRED) @ValidPassword
        String password) {

    public RegisterRequest {
        name = Normalizer.strip(name);
        email = Normalizer.email(email);
        // password conservé tel quel
    }

    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + "]";
    }
}
