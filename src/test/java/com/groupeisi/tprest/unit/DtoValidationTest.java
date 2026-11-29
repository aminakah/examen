package com.groupeisi.tprest.unit;

import com.groupeisi.tprest.dto.ProductRequest;
import com.groupeisi.tprest.dto.RegisterRequest;
import com.groupeisi.tprest.dto.UserCreateRequest;
import com.groupeisi.tprest.dto.UserUpdateRequest;
import com.groupeisi.tprest.entity.Role;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Règles de validation et de normalisation des DTO (cas valides, invalides et limites). */
public class DtoValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    public static final String EMAIL_254 = "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(57) + ".com";

    @BeforeAll
    static void init() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    private static <T> Set<String> invalidFields(T dto) {
        return validator.validate(dto).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString).collect(Collectors.toSet());
    }

    private static ProductRequest product(String name, String description, String price) {
        return new ProductRequest(name, description, price == null ? null : new BigDecimal(price));
    }

    // --- Noms -----------------------------------------------------------------------------

    @Test
    void nameIsStrippedBeforeLengthCheckAndStored() {
        ProductRequest p = product("   Clavier   ", null, "1");
        assertThat(p.name()).isEqualTo("Clavier");
        assertThat(invalidFields(p)).isEmpty();
        assertThat(invalidFields(product(" " + "x".repeat(100) + " ", null, "1"))).isEmpty();
        assertThat(invalidFields(product("ab", null, "1"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "a", "  a  "})
    void tooShortOrBlankNamesAreRejected(String name) {
        assertThat(invalidFields(product(name, null, "1"))).containsExactly("name");
        assertThat(invalidFields(new RegisterRequest(name, "a@example.com", "password1"))).containsExactly("name");
    }

    @Test
    void nullAnd101CharNamesAreRejected() {
        assertThat(invalidFields(product(null, null, "1"))).containsExactly("name");
        assertThat(invalidFields(product("x".repeat(101), null, "1"))).containsExactly("name");
    }

    // --- Email ----------------------------------------------------------------------------

    @Test
    void emailIsStrippedAndLowercasedIndependentlyOfLocale() {
        RegisterRequest r = new RegisterRequest("Awa", "  AWA.DIOP@Example.COM ", "password1");
        assertThat(r.email()).isEqualTo("awa.diop@example.com");
        // "I" en minuscule doit donner "i" même avec une locale turque
        java.util.Locale previous = java.util.Locale.getDefault();
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"));
            assertThat(new RegisterRequest("Awa", "IBRAHIMA@EXAMPLE.COM", "password1").email())
                    .isEqualTo("ibrahima@example.com");
        } finally {
            java.util.Locale.setDefault(previous);
        }
    }

    @Test
    void email254IsValidAnd255IsRejected() {
        assertThat(EMAIL_254).hasSize(254);
        assertThat(invalidFields(new RegisterRequest("Awa", EMAIL_254, "password1"))).isEmpty();
        String email255 = "a" + EMAIL_254;
        assertThat(email255).hasSize(255);
        assertThat(invalidFields(new RegisterRequest("Awa", email255, "password1"))).contains("email");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "pas-un-email", "a@b", "a b@example.com", "@example.com"})
    void invalidEmailsAreRejected(String email) {
        assertThat(invalidFields(new RegisterRequest("Awa", email, "password1"))).containsExactly("email");
    }

    @Test
    void nullEmailIsRejected() {
        assertThat(invalidFields(new RegisterRequest("Awa", null, "password1"))).containsExactly("email");
    }

    // --- Mot de passe ---------------------------------------------------------------------

    @Test
    void passwordBoundaries() {
        assertThat(invalidFields(new RegisterRequest("Awa", "a@example.com", "x".repeat(8)))).isEmpty();
        assertThat(invalidFields(new RegisterRequest("Awa", "a@example.com", "x".repeat(72)))).isEmpty();
        assertThat(invalidFields(new RegisterRequest("Awa", "a@example.com", "x".repeat(7)))).containsExactly("password");
        assertThat(invalidFields(new RegisterRequest("Awa", "a@example.com", "x".repeat(73)))).containsExactly("password");
        assertThat(invalidFields(new RegisterRequest("Awa", "a@example.com", null))).containsExactly("password");
    }

    @Test
    void passwordMinAndMaxHaveDistinctMessages() {
        String tooShort = validator.validate(new RegisterRequest("Awa", "a@example.com", "short")).iterator().next().getMessage();
        String tooLong = validator.validate(new RegisterRequest("Awa", "a@example.com", "x".repeat(73))).iterator().next().getMessage();
        assertThat(tooShort).contains("au moins 8");
        assertThat(tooLong).contains("au plus 72");
    }

    @Test
    void passwordKeepsSpacesAndCountsUnicodeCharacters() {
        RegisterRequest r = new RegisterRequest("Awa", "a@example.com", "  mot de passe  ");
        assertThat(r.password()).isEqualTo("  mot de passe  ");
        // 8 caractères Unicode dont des émojis (2 unités UTF-16 chacun) : valide
        String emoji8 = "😀😀😀😀abcd";
        assertThat(emoji8.codePointCount(0, emoji8.length())).isEqualTo(8);
        assertThat(invalidFields(new RegisterRequest("Awa", "a@example.com", emoji8))).isEmpty();
        // 7 caractères Unicode mais 8 unités UTF-16 : invalide
        String emoji7 = "😀abcdef";
        assertThat(invalidFields(new RegisterRequest("Awa", "a@example.com", emoji7))).containsExactly("password");
    }

    @Test
    void updatePasswordIsOptional() {
        UserUpdateRequest u = new UserUpdateRequest("Awa", "a@example.com", Role.USER);
        assertThat(invalidFields(u)).isEmpty();
        assertThat(u.isPasswordProvided()).isFalse();
        u.setPassword("1234567");
        assertThat(invalidFields(u)).containsExactly("password");
        assertThat(u.isPasswordProvided()).isTrue();
    }

    // --- Rôle -----------------------------------------------------------------------------

    @Test
    void roleIsRequiredOnAdminCreateAndUpdate() {
        assertThat(invalidFields(new UserCreateRequest("Awa", "a@example.com", "password1", null))).containsExactly("role");
        assertThat(invalidFields(new UserUpdateRequest("Awa", "a@example.com", null))).containsExactly("role");
        assertThat(invalidFields(new UserCreateRequest("Awa", "a@example.com", "password1", Role.ADMIN))).isEmpty();
    }

    // --- Description ----------------------------------------------------------------------

    @Test
    void descriptionBoundaries() {
        assertThat(invalidFields(product("Clavier", null, "1"))).isEmpty();
        assertThat(invalidFields(product("Clavier", "", "1"))).isEmpty();
        assertThat(invalidFields(product("Clavier", "d".repeat(1000), "1"))).isEmpty();
        assertThat(invalidFields(product("Clavier", "d".repeat(1001), "1"))).containsExactly("description");
    }

    // --- Prix -----------------------------------------------------------------------------

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "1", "12.34", "12.3", "9999999999.99"})
    void validPrices(String price) {
        assertThat(invalidFields(product("Clavier", null, price))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-1", "-0.01", "1.234", "1.230", "10000000000.00"})
    void invalidPrices(String price) {
        assertThat(invalidFields(product("Clavier", null, price))).containsExactly("price");
    }

    @Test
    void nullPriceIsRejected() {
        assertThat(invalidFields(product("Clavier", null, null))).containsExactly("price");
    }
}
