package com.groupeisi.tprest.dto;

import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.validation.Normalizer;
import com.groupeisi.tprest.validation.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import static com.groupeisi.tprest.dto.ValidationMessages.*;

@Schema(description = "Création d'un utilisateur par un ADMIN")
public record UserCreateRequest(
        @Schema(example = "Moussa Ndiaye", minLength = 2, maxLength = 100)
        @NotBlank(message = NAME_REQUIRED) @Size(min = 2, max = 100, message = NAME_SIZE)
        String name,

        @Schema(example = "moussa.ndiaye@example.com", maxLength = 254)
        @NotBlank(message = EMAIL_REQUIRED) @Email(regexp = EMAIL_REGEXP, message = EMAIL_FORMAT)
        @Size(max = 254, message = EMAIL_SIZE)
        String email,

        @Schema(example = "MotDePasseFictif2", minLength = 8, maxLength = 72)
        @NotNull(message = PASSWORD_REQUIRED) @ValidPassword
        String password,

        @Schema(example = "USER")
        @NotNull(message = ROLE_REQUIRED)
        Role role) {

    public UserCreateRequest {
        name = Normalizer.strip(name);
        email = Normalizer.email(email);
    }

    @Override
    public String toString() {
        return "UserCreateRequest[email=" + email + ", role=" + role + "]";
    }
}
