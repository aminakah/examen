package com.groupeisi.tprest.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.validation.Normalizer;
import com.groupeisi.tprest.validation.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import static com.groupeisi.tprest.dto.ValidationMessages.*;

/**
 * Modification d'un utilisateur par un ADMIN. Classe (et non record) pour distinguer
 * un password omis (hachage conservé) d'un password explicitement null (400).
 */
@Schema(description = "Modification d'un utilisateur (password facultatif : omis = inchangé)")
public class UserUpdateRequest {

    @Schema(example = "Moussa Ndiaye", minLength = 2, maxLength = 100)
    @NotBlank(message = NAME_REQUIRED)
    @Size(min = 2, max = 100, message = NAME_SIZE)
    private String name;

    @Schema(example = "moussa.ndiaye@example.com", maxLength = 254)
    @NotBlank(message = EMAIL_REQUIRED)
    @Email(regexp = EMAIL_REGEXP, message = EMAIL_FORMAT)
    @Size(max = 254, message = EMAIL_SIZE)
    private String email;

    @Schema(example = "ADMIN")
    @NotNull(message = ROLE_REQUIRED)
    private Role role;

    @Schema(example = "NouveauMotDePasse3", minLength = 8, maxLength = 72,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            description = "Facultatif. S'il est fourni, il doit être non null et valide.")
    @ValidPassword
    private String password;

    @JsonIgnore
    private boolean passwordProvided;

    public UserUpdateRequest() {
    }

    public UserUpdateRequest(String name, String email, Role role) {
        setName(name);
        setEmail(email);
        this.role = role;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = Normalizer.strip(name); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = Normalizer.email(email); }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getPassword() { return password; }

    /** Appelé par Jackson dès que la clé "password" est présente, même avec la valeur null. */
    public void setPassword(String password) {
        this.password = password;
        this.passwordProvided = true;
    }

    @JsonIgnore
    public boolean isPasswordProvided() { return passwordProvided; }

    @Override
    public String toString() {
        return "UserUpdateRequest[email=" + email + ", role=" + role + ", passwordProvided=" + passwordProvided + "]";
    }
}
