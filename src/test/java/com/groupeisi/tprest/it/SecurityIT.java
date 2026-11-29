package com.groupeisi.tprest.it;

import com.groupeisi.tprest.entity.Product;
import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.entity.User;
import com.groupeisi.tprest.security.JwtProperties;
import com.groupeisi.tprest.security.JwtService;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityIT extends AbstractIntegrationTest {

    @Autowired
    private JwtProperties jwtProperties;

    @Test
    void missingTokenIs401Json() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void tamperedTokenIs401() throws Exception {
        String[] parts = userToken.split("\\.");
        String tampered = parts[0] + "." + parts[1] + "x" + "." + parts[2];
        getAs(tampered, "/api/products").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Token invalide")));
        getAs(userToken.substring(0, userToken.length() - 3) + "abc", "/api/products")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unsignedTokenIs401() throws Exception {
        String unsigned = Jwts.builder().subject(String.valueOf(admin.getId()))
                .issuedAt(new Date()).expiration(Date.from(Instant.now().plusSeconds(900))).compact();
        getAs(unsigned, "/api/users").andExpect(status().isUnauthorized());
    }

    @Test
    void malformedTokenAndWrongSchemeAre401() throws Exception {
        getAs("n-importe-quoi", "/api/products").andExpect(status().isUnauthorized());
        mvc.perform(get("/api/products").header("Authorization", "Basic dXNlcjpwYXNz"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status", is(401)));
        mvc.perform(get("/api/products").header("Authorization", "Bearer Bearer " + userToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenIs401() throws Exception {
        // Horloge contrôlée : token émis il y a 901 secondes, donc expiré
        Clock past = Clock.fixed(Instant.now().minusSeconds(jwtProperties.ttlSeconds() + 1), ZoneOffset.UTC);
        String expired = new JwtService(jwtProperties, past).generateToken(admin.getId());
        getAs(expired, "/api/products")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Token expiré")));
    }

    @Test
    void userAndAdminOnSameRoutes() throws Exception {
        Product p = productRepository.saveAndFlush(new Product("Souris", null, new BigDecimal("9.99")));
        Map<String, Object> body = Map.of("name", "Écran", "price", 100);
        Map<String, Object> userBody = Map.of("name", "Nom", "email", "n@example.com", "password", "password1", "role", "USER");

        // Lecture produits : USER et ADMIN
        getAs(userToken, "/api/products").andExpect(status().isOk());
        getAs(adminToken, "/api/products").andExpect(status().isOk());
        getAs(userToken, "/api/products/" + p.getId()).andExpect(status().isOk());

        // Écriture produits : ADMIN seulement
        postAs(userToken, "/api/products", body).andExpect(status().isForbidden()).andExpect(jsonPath("$.status", is(403)));
        putAs(userToken, "/api/products/" + p.getId(), body).andExpect(status().isForbidden());
        deleteAs(userToken, "/api/products/" + p.getId()).andExpect(status().isForbidden());
        assertThat(productRepository.findById(p.getId()).orElseThrow().getName()).isEqualTo("Souris");

        // Utilisateurs : ADMIN seulement, même pour consulter son propre compte
        getAs(userToken, "/api/users").andExpect(status().isForbidden());
        getAs(userToken, "/api/users/" + user.getId()).andExpect(status().isForbidden());
        postAs(userToken, "/api/users", userBody).andExpect(status().isForbidden());
        putAs(userToken, "/api/users/" + user.getId(), Map.of("name", "X", "email", "x@example.com", "role", "ADMIN"))
                .andExpect(status().isForbidden());
        deleteAs(userToken, "/api/users/" + admin.getId()).andExpect(status().isForbidden());
        assertThat(userRepository.count()).isEqualTo(2);
        assertThat(userRepository.findById(user.getId()).orElseThrow().getRole()).isEqualTo(Role.USER);

        getAs(adminToken, "/api/users").andExpect(status().isOk());
        getAs(adminToken, "/api/users/" + user.getId()).andExpect(status().isOk());
    }

    @Test
    void deletedAccountTokenIs401() throws Exception {
        User temp = saveUser("Temporaire", "temp@example.com", Role.ADMIN);
        String token = jwtService.generateToken(temp.getId());
        getAs(token, "/api/users").andExpect(status().isOk());
        deleteAs(adminToken, "/api/users/" + temp.getId()).andExpect(status().isNoContent());
        getAs(token, "/api/users").andExpect(status().isUnauthorized());
        getAs(token, "/api/products").andExpect(status().isUnauthorized());
    }

    @Test
    void demotedAdminLosesRightsOnNextRequestWithSameToken() throws Exception {
        User second = saveUser("Second Admin", "second@example.com", Role.ADMIN);
        String token = jwtService.generateToken(second.getId());
        getAs(token, "/api/users").andExpect(status().isOk());

        putAs(adminToken, "/api/users/" + second.getId(),
                Map.of("name", "Second Admin", "email", "second@example.com", "role", "USER"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role", is("USER")));

        getAs(token, "/api/users").andExpect(status().isForbidden());
        getAs(token, "/api/products").andExpect(status().isOk());
    }

    @Test
    void promotedUserGainsAdminRightsWithExistingToken() throws Exception {
        getAs(userToken, "/api/users").andExpect(status().isForbidden());
        User u = userRepository.findById(user.getId()).orElseThrow();
        u.setRole(Role.ADMIN);
        userRepository.saveAndFlush(u);
        getAs(userToken, "/api/users").andExpect(status().isOk());
    }

    @Test
    void documentationIsPublicButBusinessRoutesStayProtected() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type", is("http")))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme", is("bearer")))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat", is("JWT")))
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/auth/register'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/products'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/users/{id}'].delete.security[0].bearerAuth").exists());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
    }

    @Test
    void openApiDocumentNeverExposesPasswordInResponses() throws Exception {
        String doc = mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        var schemas = json.readTree(doc).get("components").get("schemas");
        assertThat(schemas.get("UserResponse").get("properties").has("password")).isFalse();
        assertThat(schemas.get("UserResponse").get("properties").has("passwordHash")).isFalse();
        assertThat(schemas.get("RegisterRequest").get("properties").has("password")).isTrue();
        assertThat(schemas.get("RegisterRequest").get("properties").has("role")).isFalse();
    }

    @Test
    void noSessionNorCookieIsCreated() throws Exception {
        MvcResult login = postAs(null, "/api/auth/login", Map.of("email", "admin@example.com", "password", PASSWORD))
                .andExpect(status().isOk()).andReturn();
        assertThat(login.getRequest().getSession(false)).isNull();
        assertThat(login.getResponse().getHeader("Set-Cookie")).isNull();

        MvcResult authenticated = getAs(adminToken, "/api/users").andExpect(status().isOk()).andReturn();
        assertThat(authenticated.getRequest().getSession(false)).isNull();
        assertThat(authenticated.getResponse().getHeader("Set-Cookie")).isNull();

        MvcResult denied = mvc.perform(get("/api/users")).andExpect(status().isUnauthorized()).andReturn();
        assertThat(denied.getRequest().getSession(false)).isNull();

        // Un appel suivant sans token n'est pas authentifié (pas d'état conservé)
        mvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void errorsNeverLeakToken() throws Exception {
        String body = getAs(userToken, "/api/users").andExpect(status().isForbidden())
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain(userToken).contains("\"status\":403");
        getAs(userToken + "x", "/api/users").andExpect(jsonPath("$.message", containsString("Token")));
    }
}
