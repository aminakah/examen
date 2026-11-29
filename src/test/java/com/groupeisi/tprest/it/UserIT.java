package com.groupeisi.tprest.it;

import com.groupeisi.tprest.dto.ValidationMessages;
import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserIT extends AbstractIntegrationTest {

    private static final String EMAIL_254 = com.groupeisi.tprest.unit.DtoValidationTest.EMAIL_254;

    private static Map<String, Object> createBody(Object name, Object email, Object password, Object role) {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("email", email);
        m.put("password", password);
        m.put("role", role);
        return m;
    }

    private static Map<String, Object> updateBody(Object name, Object email, Object role) {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("email", email);
        m.put("role", role);
        return m;
    }

    private String hashOf(Long id) {
        return userRepository.findById(id).orElseThrow().getPasswordHash();
    }

    @Test
    void fullCrudWithAdmin() throws Exception {
        MvcResult created = postAs(adminToken, "/api/users",
                createBody("  Moussa Ndiaye ", " Moussa@Example.com ", "password1", "ADMIN"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/users/")))
                .andExpect(jsonPath("$.name", is("Moussa Ndiaye")))
                .andExpect(jsonPath("$.email", is("moussa@example.com")))
                .andExpect(jsonPath("$.role", is("ADMIN")))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();
        long id = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        getAs(adminToken, "/api/users").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].password").doesNotExist())
                .andExpect(jsonPath("$[*].passwordHash").doesNotExist());
        getAs(adminToken, "/api/users/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.email", is("moussa@example.com")));

        putAs(adminToken, "/api/users/" + id, updateBody("Moussa N.", "moussa.n@example.com", "USER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role", is("USER")))
                .andExpect(jsonPath("$.email", is("moussa.n@example.com")));

        deleteAs(adminToken, "/api/users/" + id).andExpect(status().isNoContent()).andExpect(content().string(""));
        getAs(adminToken, "/api/users/" + id).andExpect(status().isNotFound());
        deleteAs(adminToken, "/api/users/" + id).andExpect(status().isNotFound());
    }

    @Test
    void numericRoleIsRejected() throws Exception {
        long count = userRepository.count();
        for (Object role : new Object[]{0, 1, "1"}) {
            postAs(adminToken, "/api/users", createBody("Nom", "rang@example.com", "password1", role))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.role").exists());
            putAs(adminToken, "/api/users/" + user.getId(), updateBody("Nom", "user@example.com", role))
                    .andExpect(status().isBadRequest());
        }
        assertThat(userRepository.count()).isEqualTo(count);
        assertThat(userRepository.findById(user.getId()).orElseThrow().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void roleIsStoredAsLabel() throws Exception {
        postAs(adminToken, "/api/users", createBody("Moussa", "m@example.com", "password1", "USER"))
                .andExpect(status().isCreated());
        assertThat(userRepository.findByEmail("m@example.com").orElseThrow().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void createValidationBoundaries() throws Exception {
        postAs(adminToken, "/api/users", createBody("ab", EMAIL_254, "x".repeat(72), "USER")).andExpect(status().isCreated());
        postAs(adminToken, "/api/users", createBody("x".repeat(100), "b@example.com", "        ", "USER"))
                .andExpect(status().isCreated());
        assertThat(passwordEncoder.matches("        ", userRepository.findByEmail("b@example.com").orElseThrow().getPasswordHash())).isTrue();
        long count = userRepository.count();

        postAs(adminToken, "/api/users", createBody("a", "c@example.com", "password1", "USER"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.name").exists());
        postAs(adminToken, "/api/users", createBody("x".repeat(101), "c@example.com", "password1", "USER"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.name").exists());
        postAs(adminToken, "/api/users", createBody("Nom", "a" + EMAIL_254, "password1", "USER"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists());
        postAs(adminToken, "/api/users", createBody("Nom", "c@example.com", "x".repeat(7), "USER"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.password", containsString("au moins 8")));
        postAs(adminToken, "/api/users", createBody("Nom", "c@example.com", "x".repeat(73), "USER"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.password", containsString("au plus 72")));
        postAs(adminToken, "/api/users", createBody("Nom", "c@example.com", null, "USER"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.password", is(ValidationMessages.PASSWORD_REQUIRED)));
        postAs(adminToken, "/api/users", "{\"name\":\"Nom\",\"email\":\"c@example.com\",\"role\":\"USER\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.password").exists());
        postAs(adminToken, "/api/users", "{\"name\":\"Nom\",\"email\":\"c@example.com\",\"password\":\"password1\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.role").exists());
        postAs(adminToken, "/api/users", createBody("Nom", "c@example.com", "password1", "SUPERADMIN"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.role", containsString("USER, ADMIN")));
        postAs(adminToken, "/api/users", createBody("Nom", null, "password1", "USER"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists());

        assertThat(userRepository.count()).isEqualTo(count);
        assertThat(userRepository.existsByEmail("c@example.com")).isFalse();
    }

    @Test
    void duplicateEmailOnCreateIs409AfterNormalization() throws Exception {
        long count = userRepository.count();
        postAs(adminToken, "/api/users", createBody("Doublon", "  USER@EXAMPLE.COM", "password1", "USER"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.errors.email").exists());
        assertThat(userRepository.count()).isEqualTo(count);
    }

    @Test
    void updateConflictsAndOwnEmail() throws Exception {
        // Conserver son propre email : OK
        putAs(adminToken, "/api/users/" + user.getId(), updateBody("User Renommé", " USER@example.com", "USER"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name", is("User Renommé")));
        // Email d'un autre compte (après normalisation) : 409 sans modification
        putAs(adminToken, "/api/users/" + user.getId(), updateBody("Autre nom", "Admin@Example.com ", "ADMIN"))
                .andExpect(status().isConflict());
        User after = userRepository.findById(user.getId()).orElseThrow();
        assertThat(after.getName()).isEqualTo("User Renommé");
        assertThat(after.getEmail()).isEqualTo("user@example.com");
        assertThat(after.getRole()).isEqualTo(Role.USER);
    }

    @Test
    void omittedPasswordKeepsExistingHash() throws Exception {
        String before = hashOf(user.getId());
        putAs(adminToken, "/api/users/" + user.getId(), updateBody("User Test", "user@example.com", "USER"))
                .andExpect(status().isOk());
        assertThat(hashOf(user.getId())).isEqualTo(before);
        postAs(null, "/api/auth/login", Map.of("email", "user@example.com", "password", PASSWORD)).andExpect(status().isOk());
    }

    @Test
    void passwordChangeAllowsNewAndRejectsOld() throws Exception {
        String before = hashOf(user.getId());
        Map<String, Object> body = updateBody("User Test", "user@example.com", "USER");
        body.put("password", "NouveauMotDePasse2");
        putAs(adminToken, "/api/users/" + user.getId(), body)
                .andExpect(status().isOk()).andExpect(jsonPath("$.password").doesNotExist());
        String after = hashOf(user.getId());
        assertThat(after).isNotEqualTo(before).startsWith("$2");
        assertThat(passwordEncoder.matches("NouveauMotDePasse2", after)).isTrue();

        postAs(null, "/api/auth/login", Map.of("email", "user@example.com", "password", "NouveauMotDePasse2"))
                .andExpect(status().isOk());
        postAs(null, "/api/auth/login", Map.of("email", "user@example.com", "password", PASSWORD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidPutLeavesAccountUnchanged() throws Exception {
        String hash = hashOf(user.getId());
        Map<String, Object> nullPassword = updateBody("Nouveau", "nouveau@example.com", "ADMIN");
        nullPassword.put("password", null);
        putAs(adminToken, "/api/users/" + user.getId(), nullPassword)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.password").exists());

        Map<String, Object> shortPassword = updateBody("Nouveau", "nouveau@example.com", "ADMIN");
        shortPassword.put("password", "1234567");
        putAs(adminToken, "/api/users/" + user.getId(), shortPassword).andExpect(status().isBadRequest());

        putAs(adminToken, "/api/users/" + user.getId(), updateBody("Nouveau", "nouveau@example.com", "ROOT"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.role").exists());
        putAs(adminToken, "/api/users/" + user.getId(), updateBody("Nouveau", "nouveau@example.com", null))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.role").exists());
        putAs(adminToken, "/api/users/" + user.getId(), updateBody("Nouveau", "pas-un-email", "USER"))
                .andExpect(status().isBadRequest());

        User after = userRepository.findById(user.getId()).orElseThrow();
        assertThat(after.getName()).isEqualTo("User Test");
        assertThat(after.getEmail()).isEqualTo("user@example.com");
        assertThat(after.getRole()).isEqualTo(Role.USER);
        assertThat(after.getPasswordHash()).isEqualTo(hash);
    }

    @Test
    void putDoesNotCreateMissingUserAndBadIdIs400() throws Exception {
        long count = userRepository.count();
        putAs(adminToken, "/api/users/999999", updateBody("Nom", "nouveau@example.com", "USER"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status", is(404)));
        getAs(adminToken, "/api/users/999999").andExpect(status().isNotFound());
        deleteAs(adminToken, "/api/users/999999").andExpect(status().isNotFound());
        getAs(adminToken, "/api/users/abc").andExpect(status().isBadRequest());
        assertThat(userRepository.count()).isEqualTo(count);
    }

    @Test
    void responsesNeverContainPasswordOrHash() throws Exception {
        String hash = hashOf(user.getId());
        for (String body : new String[]{
                getAs(adminToken, "/api/users").andReturn().getResponse().getContentAsString(),
                getAs(adminToken, "/api/users/" + user.getId()).andReturn().getResponse().getContentAsString(),
                postAs(adminToken, "/api/users", createBody("Nom", "x@example.com", "SecretVisible9", "USER"))
                        .andReturn().getResponse().getContentAsString(),
                postAs(adminToken, "/api/users", createBody("Nom", "x@example.com", "SecretVisible9", "USER"))
                        .andReturn().getResponse().getContentAsString(), // 409
                postAs(adminToken, "/api/users", createBody("N", "y@example.com", "SecretVisible9", "USER"))
                        .andReturn().getResponse().getContentAsString() // 400
        }) {
            assertThat(body).doesNotContain(hash, "SecretVisible9", "password\":", "passwordHash", "$2a$");
        }
    }
}
