package com.groupeisi.tprest.it;

import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIT extends AbstractIntegrationTest {

    @Test
    void registerCreatesUserWithRoleUserAndNormalizedValues() throws Exception {
        MvcResult result = postAs(null, "/api/auth/register",
                Map.of("name", "  Awa Diop  ", "email", "  AWA.Diop@Example.COM ", "password", "  mot de passe "))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/users/")))
                .andExpect(jsonPath("$.role", is("USER")))
                .andExpect(jsonPath("$.name", is("Awa Diop")))
                .andExpect(jsonPath("$.email", is("awa.diop@example.com")))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();
        assertThat(result.getResponse().getContentAsString()).doesNotContain("$2a$", "mot de passe");

        User saved = userRepository.findByEmail("awa.diop@example.com").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.getName()).isEqualTo("Awa Diop");
        assertThat(saved.getPasswordHash()).startsWith("$2").isNotEqualTo("  mot de passe ");
        assertThat(passwordEncoder.matches("  mot de passe ", saved.getPasswordHash())).isTrue();

        // Connexion possible avec le mot de passe exact (espaces compris)
        postAs(null, "/api/auth/login", Map.of("email", "AWA.DIOP@example.com ", "password", "  mot de passe "))
                .andExpect(status().isOk());
        postAs(null, "/api/auth/login", Map.of("email", "awa.diop@example.com", "password", "mot de passe"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerWithRoleIsRejectedAndCreatesNothing() throws Exception {
        long before = userRepository.count();
        postAs(null, "/api/auth/register",
                Map.of("name", "Pirate", "email", "pirate@example.com", "password", "password1", "role", "ADMIN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.role").exists());
        postAs(null, "/api/auth/register",
                Map.of("name", "Pirate", "email", "pirate@example.com", "password", "password1", "role", "USER"))
                .andExpect(status().isBadRequest());
        assertThat(userRepository.count()).isEqualTo(before);
        assertThat(userRepository.existsByEmail("pirate@example.com")).isFalse();
    }

    @Test
    void registerWithExistingEmailAfterNormalizationIs409() throws Exception {
        long before = userRepository.count();
        postAs(null, "/api/auth/register", Map.of("name", "Doublon", "email", " USER@Example.com ", "password", "password1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.errors.email").exists());
        assertThat(userRepository.count()).isEqualTo(before);
    }

    @Test
    void registerWithInvalidDataIs400WithFieldErrors() throws Exception {
        postAs(null, "/api/auth/register", Map.of("name", " ", "email", "invalide", "password", "court"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Données invalides")))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(jsonPath("$.errors.password", containsString("au moins 8")));
        assertThat(userRepository.count()).isEqualTo(2);
    }

    @Test
    void loginSucceedsWithNormalizedEmail() throws Exception {
        MvcResult result = postAs(null, "/api/auth/login", Map.of("email", "  ADMIN@example.com ", "password", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType", is("Bearer")))
                .andExpect(jsonPath("$.expiresIn", is(900)))
                .andExpect(jsonPath("$.accessToken").isString())
                .andReturn();
        String token = json.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
        assertThat(jwtService.extractUserId(token)).isEqualTo(admin.getId());
        getAs(token, "/api/users").andExpect(status().isOk());
    }

    @Test
    void unknownEmailAndWrongPasswordGiveSameGeneric401() throws Exception {
        String unknown = postAs(null, "/api/auth/login", Map.of("email", "inconnu@example.com", "password", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andReturn().getResponse().getContentAsString();
        String wrong = postAs(null, "/api/auth/login", Map.of("email", "admin@example.com", "password", "mauvais-mdp"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(unknown).get("message")).isEqualTo(json.readTree(wrong).get("message"));
        assertThat(wrong).doesNotContain("mauvais-mdp");
    }

    @Test
    void malformedLoginBodyIs400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
        postAs(null, "/api/auth/login", Map.of("email", "admin@example.com"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void createdLocationPointsToUserResource() throws Exception {
        MvcResult r = postAs(null, "/api/auth/register", Map.of("name", "Loc", "email", "loc@example.com", "password", "password1"))
                .andExpect(status().isCreated()).andReturn();
        long id = json.readTree(r.getResponse().getContentAsString()).get("id").asLong();
        assertThat(r.getResponse().getHeader("Location")).endsWith("/api/users/" + id);
        getAs(adminToken, "/api/users/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.email", endsWith("loc@example.com")));
    }
}
