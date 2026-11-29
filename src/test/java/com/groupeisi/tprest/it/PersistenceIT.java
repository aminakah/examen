package com.groupeisi.tprest.it;

import com.groupeisi.tprest.entity.Product;
import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.entity.User;
import com.groupeisi.tprest.repository.ProductRepository;
import com.groupeisi.tprest.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests PostgreSQL directs, sans passer par l'API ni par le contrôle préalable du service :
 * mapping, contraintes et persistance.
 */
@SpringBootTest
@ActiveProfiles("test")
class PersistenceIT {

    @DynamicPropertySource
    static void jwt(DynamicPropertyRegistry registry) {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        registry.add("app.jwt.secret-base64", () -> Base64.getEncoder().encodeToString(key));
    }

    @Autowired UserRepository userRepository;
    @Autowired ProductRepository productRepository;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        productRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void postgresRejectsDuplicateNormalizedEmailBypassingService() {
        userRepository.saveAndFlush(new User("Premier", "dup@example.com", "$2a$10$hashfictif", Role.USER));
        assertThatThrownBy(() ->
                userRepository.saveAndFlush(new User("Second", "dup@example.com", "$2a$10$hashfictif", Role.ADMIN)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(User.EMAIL_UNIQUE_CONSTRAINT);
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void roleIsStoredAsLabelNotOrdinal() {
        User u = userRepository.saveAndFlush(new User("Admin", "a@example.com", "$2a$10$hashfictif", Role.ADMIN));
        String raw = jdbc.queryForObject("select role from app_user where id = ?", String.class, u.getId());
        assertThat(raw).isEqualTo("ADMIN");
        assertThatThrownBy(() -> jdbc.update(
                "insert into app_user(name, email, password_hash, role) values ('X', 'x@example.com', 'h', 'ROOT')"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void priceIsNumeric12_2AndMustBePositive() {
        Product p = productRepository.saveAndFlush(new Product("Clavier", null, new BigDecimal("12.34")));
        BigDecimal raw = jdbc.queryForObject("select price from product where id = ?", BigDecimal.class, p.getId());
        assertThat(raw).isEqualTo(new BigDecimal("12.34"));
        Integer scale = jdbc.queryForObject(
                "select numeric_scale from information_schema.columns where table_name='product' and column_name='price'",
                Integer.class);
        assertThat(scale).isEqualTo(2);
        assertThatThrownBy(() -> jdbc.update("insert into product(name, price) values ('Gratuit', 0)"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void identifiersAreGeneratedByTheDatabase() {
        Product a = productRepository.saveAndFlush(new Product("A1", null, BigDecimal.ONE));
        Product b = productRepository.saveAndFlush(new Product("B1", null, BigDecimal.ONE));
        assertThat(a.getId()).isNotNull();
        assertThat(b.getId()).isGreaterThan(a.getId());
    }

    @Test
    void columnLengthsMatchValidationRules() {
        assertThat(length("app_user", "name")).isEqualTo(100);
        assertThat(length("app_user", "email")).isEqualTo(254);
        assertThat(length("product", "name")).isEqualTo(100);
        assertThat(length("product", "description")).isEqualTo(1000);
    }

    private Integer length(String table, String column) {
        return jdbc.queryForObject("select character_maximum_length from information_schema.columns "
                + "where table_name = ? and column_name = ?", Integer.class, table, column);
    }
}
