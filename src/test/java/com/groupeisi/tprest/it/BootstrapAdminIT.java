package com.groupeisi.tprest.it;

import com.groupeisi.tprest.config.BootstrapAdminRunner;
import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.entity.User;
import com.groupeisi.tprest.service.UserService;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Logique du profil bootstrap, exécutée contre PostgreSQL avec des variables simulées. */
class BootstrapAdminIT extends AbstractIntegrationTest {

    @Autowired Validator validator;
    @Autowired UserService userService;

    @BeforeEach
    void onlyUsers() {
        userRepository.deleteAll();
        user = saveUser("User Test", "user@example.com", Role.USER);
    }

    private BootstrapAdminRunner runner(String name, String email, String password) {
        MockEnvironment env = new MockEnvironment();
        if (name != null) env.setProperty("BOOTSTRAP_ADMIN_NAME", name);
        if (email != null) env.setProperty("BOOTSTRAP_ADMIN_EMAIL", email);
        if (password != null) env.setProperty("BOOTSTRAP_ADMIN_PASSWORD", password);
        return new BootstrapAdminRunner(env, validator, userService);
    }

    @Test
    void createsFirstAdminWithNormalizationAndBcrypt() {
        runner("  Premier Admin ", " Root@Example.COM ", "Admin Pass 2026").run(null);
        User created = userRepository.findByEmail("root@example.com").orElseThrow();
        assertThat(created.getRole()).isEqualTo(Role.ADMIN);
        assertThat(created.getName()).isEqualTo("Premier Admin");
        assertThat(passwordEncoder.matches("Admin Pass 2026", created.getPasswordHash())).isTrue();
    }

    @Test
    void rerunWhenAdminExistsChangesNothing() {
        runner("Premier Admin", "root@example.com", "AdminPass2026").run(null);
        List<String> before = snapshot();
        runner("Autre Admin", "autre@example.com", "AutrePass2026").run(null);
        runner("Premier Admin", "root@example.com", "NouveauPass2026").run(null);
        assertThat(snapshot()).isEqualTo(before);
        assertThat(userRepository.existsByEmail("autre@example.com")).isFalse();
    }

    @Test
    void emailOfExistingUserStopsInitializationWithoutPromotion() {
        String hash = user.getPasswordHash();
        assertThatThrownBy(() -> runner("Admin", "USER@example.com", "AdminPass2026").run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("déjà utilisé")
                .hasMessageNotContaining("AdminPass2026");
        User after = userRepository.findById(user.getId()).orElseThrow();
        assertThat(after.getRole()).isEqualTo(Role.USER);
        assertThat(after.getPasswordHash()).isEqualTo(hash);
        assertThat(userRepository.existsByRole(Role.ADMIN)).isFalse();
    }

    @Test
    void missingOrInvalidVariablesStopInitialization() {
        assertThatThrownBy(() -> runner("Admin", "root@example.com", null).run(null))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("BOOTSTRAP_ADMIN_PASSWORD");
        assertThatThrownBy(() -> runner("Admin", "root@example.com", "court").run(null))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("password")
                .hasMessageNotContaining("court\"");
        assertThat(userRepository.existsByRole(Role.ADMIN)).isFalse();
    }

    private List<String> snapshot() {
        return userRepository.findAll().stream()
                .map(u -> u.getId() + "|" + u.getName() + "|" + u.getEmail() + "|" + u.getRole() + "|" + u.getPasswordHash())
                .sorted().toList();
    }
}
