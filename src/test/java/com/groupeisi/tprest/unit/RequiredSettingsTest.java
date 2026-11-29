package com.groupeisi.tprest.unit;

import com.groupeisi.tprest.config.RequiredSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequiredSettingsTest {

    private static MockEnvironment environment() {
        return new MockEnvironment()
                .withProperty("spring.datasource.url", "${DB_URL}")
                .withProperty("spring.datasource.username", "${DB_USERNAME}")
                .withProperty("spring.datasource.password", "${DB_PASSWORD}")
                .withProperty("app.jwt.secret-base64", "${JWT_SECRET_BASE64}")
                .withProperty("app.jwt.ttl-seconds", "${JWT_TTL_SECONDS}")
                .withProperty("DB_URL", "x").withProperty("DB_USERNAME", "x").withProperty("DB_PASSWORD", "x")
                .withProperty("JWT_SECRET_BASE64", "x").withProperty("JWT_TTL_SECONDS", "900");
    }

    @Test
    void completeConfigurationIsAccepted() {
        assertThatCode(() -> RequiredSettings.check(environment())).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"DB_URL", "DB_USERNAME", "DB_PASSWORD", "JWT_SECRET_BASE64", "JWT_TTL_SECONDS"})
    void missingOrEmptyVariablePreventsStartup(String variable) {
        MockEnvironment empty = environment().withProperty(variable, "");
        assertThatThrownBy(() -> RequiredSettings.check(empty))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining(variable);

        MockEnvironment missing = environment();
        ((org.springframework.mock.env.MockPropertySource) missing.getPropertySources()
                .get("mockProperties")).getSource().remove(variable);
        assertThatThrownBy(() -> RequiredSettings.check(missing))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining(variable);
    }
}
