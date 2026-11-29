package com.groupeisi.tprest.it;

import com.groupeisi.tprest.entity.Product;
import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.entity.User;
import com.groupeisi.tprest.unit.DtoValidationTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tableau X.3 du sujet appliqué à chaque route d'écriture : inscription, POST et PUT utilisateur,
 * POST et PUT produit. Chaque refus vérifie aussi que la base n'a pas changé.
 */
class ValidationMatrixIT extends AbstractIntegrationTest {

    /** Marqueur : le champ est retiré du corps JSON. */
    private static final String ABSENT = "<absent>";
    private static final String EMAIL_254 = DtoValidationTest.EMAIL_254;

    enum Route { REGISTER, USER_POST, USER_PUT, PRODUCT_POST, PRODUCT_PUT }

    private static final List<Route> USER_ROUTES = List.of(Route.REGISTER, Route.USER_POST, Route.USER_PUT);
    private static final List<Route> ADMIN_USER_ROUTES = List.of(Route.USER_POST, Route.USER_PUT);
    private static final List<Route> PRODUCT_ROUTES = List.of(Route.PRODUCT_POST, Route.PRODUCT_PUT);

    private static void add(List<Arguments> cases, List<Route> routes, String field, Object... values) {
        for (Route route : routes) {
            for (Object value : values) {
                cases.add(Arguments.of(route, field, value));
            }
        }
    }

    static Stream<Arguments> validCases() {
        List<Arguments> c = new ArrayList<>();
        add(c, List.of(Route.values()), "name", "ab", "x".repeat(100), "  Clavier  ", "  " + "x".repeat(100) + "  ");
        add(c, USER_ROUTES, "email", "valide@example.com", "  VALIDE@Example.COM ", EMAIL_254);
        add(c, USER_ROUTES, "password", "x".repeat(8), "x".repeat(72), "  avec espaces  ");
        add(c, ADMIN_USER_ROUTES, "role", "USER", "ADMIN");
        add(c, PRODUCT_ROUTES, "description", ABSENT, null, "", "d".repeat(1000));
        add(c, PRODUCT_ROUTES, "price", new BigDecimal("0.01"), 1, new BigDecimal("12.34"));
        c.add(Arguments.of(Route.USER_PUT, "password", ABSENT));
        return c.stream();
    }

    static Stream<Arguments> invalidCases() {
        List<Arguments> c = new ArrayList<>();
        add(c, List.of(Route.values()), "name", ABSENT, null, "", "   ", "a", "  a  ", "x".repeat(101));
        add(c, USER_ROUTES, "email", ABSENT, null, "incorrect", "a" + EMAIL_254);
        add(c, USER_ROUTES, "password", null, "x".repeat(7), "x".repeat(73));
        add(c, List.of(Route.REGISTER, Route.USER_POST), "password", ABSENT);
        add(c, ADMIN_USER_ROUTES, "role", ABSENT, null, "ROOT");
        add(c, List.of(Route.REGISTER), "role", "USER", "ADMIN", null);
        add(c, PRODUCT_ROUTES, "description", "d".repeat(1001));
        add(c, PRODUCT_ROUTES, "price", ABSENT, null, 0, -1, new BigDecimal("1.234"), new BigDecimal("1.230"));
        return c.stream();
    }

    @ParameterizedTest(name = "[{index}] {0} {1}")
    @MethodSource("validCases")
    void validValuesAreAcceptedAndStoredNormalized(Route route, String field, Object value) throws Exception {
        String hashBefore = userRepository.findById(user.getId()).orElseThrow().getPasswordHash();
        Product product = existingProduct();
        String response = send(route, field, value, product)
                .andExpect(status().is(route.name().endsWith("PUT") ? 200 : 201))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(response).get("id").asLong();

        if (PRODUCT_ROUTES.contains(route)) {
            Product saved = productRepository.findById(id).orElseThrow();
            switch (field) {
                case "name" -> assertThat(saved.getName()).isEqualTo(((String) value).strip());
                case "description" -> assertThat(saved.getDescription()).isEqualTo(ABSENT.equals(value) ? null : value);
                default -> assertThat(saved.getPrice()).isEqualByComparingTo(value.toString());
            }
            return;
        }
        User saved = userRepository.findById(id).orElseThrow();
        switch (field) {
            case "name" -> assertThat(saved.getName()).isEqualTo(((String) value).strip());
            case "email" -> assertThat(saved.getEmail()).isEqualTo(((String) value).strip().toLowerCase());
            case "role" -> assertThat(saved.getRole()).isEqualTo(Role.valueOf((String) value));
            default -> {
                if (ABSENT.equals(value)) {
                    assertThat(saved.getPasswordHash()).isEqualTo(hashBefore);
                } else {
                    assertThat(passwordEncoder.matches((String) value, saved.getPasswordHash())).isTrue();
                }
            }
        }
    }

    @ParameterizedTest(name = "[{index}] {0} {1}")
    @MethodSource("invalidCases")
    void invalidValuesAre400AndLeaveDatabaseUnchanged(Route route, String field, Object value) throws Exception {
        Product product = existingProduct();
        List<String> before = snapshot();
        send(route, field, value, product)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors." + field).exists());
        assertThat(snapshot()).isEqualTo(before);
    }

    private Product existingProduct() {
        return productRepository.saveAndFlush(new Product("Souris", "Optique", new BigDecimal("19.90")));
    }

    private ResultActions send(Route route, String field, Object value, Product product) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", "Nom valide");
        if (PRODUCT_ROUTES.contains(route)) {
            body.put("price", 5);
        } else {
            body.put("email", "nouveau@example.com");
            body.put("password", "password1");
            if (route != Route.REGISTER) {
                body.put("role", "USER");
            }
        }
        if (ABSENT.equals(value)) {
            body.remove(field);
        } else {
            body.put(field, value);
        }
        return switch (route) {
            case REGISTER -> postAs(null, "/api/auth/register", body);
            case USER_POST -> postAs(adminToken, "/api/users", body);
            case USER_PUT -> putAs(adminToken, "/api/users/" + user.getId(), body);
            case PRODUCT_POST -> postAs(adminToken, "/api/products", body);
            case PRODUCT_PUT -> putAs(adminToken, "/api/products/" + product.getId(), body);
        };
    }

    private List<String> snapshot() {
        Stream<String> users = userRepository.findAll().stream().map(u -> "U|" + u.getId() + "|" + u.getName()
                + "|" + u.getEmail() + "|" + u.getRole() + "|" + u.getPasswordHash());
        Stream<String> products = productRepository.findAll().stream().map(p -> "P|" + p.getId() + "|" + p.getName()
                + "|" + p.getDescription() + "|" + p.getPrice());
        return Stream.concat(users, products).sorted().toList();
    }
}
