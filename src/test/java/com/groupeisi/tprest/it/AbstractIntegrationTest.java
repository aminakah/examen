package com.groupeisi.tprest.it;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.entity.User;
import com.groupeisi.tprest.repository.ProductRepository;
import com.groupeisi.tprest.repository.UserRepository;
import com.groupeisi.tprest.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.security.SecureRandom;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Base des tests d'intégration : contexte Spring complet (configuration de sécurité réelle)
 * sur la base PostgreSQL de test (profil test). La clé JWT est générée aléatoirement.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    private static final String TEST_JWT_KEY;

    static {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        TEST_JWT_KEY = Base64.getEncoder().encodeToString(key);
    }

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret-base64", () -> TEST_JWT_KEY);
    }

    protected static final String PASSWORD = "MotDePasseTest1";

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected UserRepository userRepository;
    @Autowired protected ProductRepository productRepository;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected JwtService jwtService;

    protected User admin;
    protected User user;
    protected String adminToken;
    protected String userToken;

    @BeforeEach
    void resetDatabase() {
        productRepository.deleteAll();
        userRepository.deleteAll();
        admin = saveUser("Admin Test", "admin@example.com", Role.ADMIN);
        user = saveUser("User Test", "user@example.com", Role.USER);
        adminToken = jwtService.generateToken(admin.getId());
        userToken = jwtService.generateToken(user.getId());
    }

    protected User saveUser(String name, String email, Role role) {
        return userRepository.saveAndFlush(new User(name, email, passwordEncoder.encode(PASSWORD), role));
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    protected ResultActions perform(MockHttpServletRequestBuilder request, String token) throws Exception {
        if (token != null) {
            request.header("Authorization", bearer(token));
        }
        return mvc.perform(request);
    }

    protected ResultActions getAs(String token, String url) throws Exception {
        return perform(get(url), token);
    }

    protected ResultActions postAs(String token, String url, Object body) throws Exception {
        return perform(post(url).contentType(MediaType.APPLICATION_JSON).content(toJson(body)), token);
    }

    protected ResultActions putAs(String token, String url, Object body) throws Exception {
        return perform(put(url).contentType(MediaType.APPLICATION_JSON).content(toJson(body)), token);
    }

    protected ResultActions deleteAs(String token, String url) throws Exception {
        return perform(delete(url), token);
    }

    private String toJson(Object body) throws Exception {
        return body instanceof String s ? s : json.writeValueAsString(body);
    }
}
