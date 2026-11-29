package com.groupeisi.tprest.dto;

import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

/** Réponse utilisateur : jamais de mot de passe ni de hachage. */
@Schema(description = "Utilisateur")
public record UserResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Awa Diop") String name,
        @Schema(example = "awa.diop@example.com") String email,
        @Schema(example = "USER") Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
