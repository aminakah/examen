package com.groupeisi.tprest.config;

import com.groupeisi.tprest.dto.UserCreateRequest;
import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.service.UserService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Création du premier ADMIN, uniquement avec le profil "bootstrap" (désactivé par défaut).
 * Mêmes validations (Bean Validation) et même hachage BCrypt que les autres créations.
 * Aucun endpoint public ni mot de passe par défaut.
 */
@Component
@Profile("bootstrap")
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final Environment env;
    private final Validator validator;
    private final UserService userService;

    public BootstrapAdminRunner(Environment env, Validator validator, UserService userService) {
        this.env = env;
        this.validator = validator;
        this.userService = userService;
    }

    @Override
    public void run(ApplicationArguments args) {
        String name = required("BOOTSTRAP_ADMIN_NAME");
        String email = required("BOOTSTRAP_ADMIN_EMAIL");
        String password = required("BOOTSTRAP_ADMIN_PASSWORD");

        UserCreateRequest request = new UserCreateRequest(name, email, password, Role.ADMIN);
        Set<ConstraintViolation<UserCreateRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            // Seuls le nom du champ et la règle sont affichés, jamais la valeur.
            String details = violations.stream()
                    .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                    .map(v -> v.getPropertyPath() + " : " + v.getMessage())
                    .collect(Collectors.joining("; "));
            throw new IllegalStateException("Initialisation ADMIN arrêtée, valeurs invalides : " + details);
        }

        if (userService.bootstrapAdmin(request)) {
            log.info("Premier ADMIN créé ({}). Arrêtez l'application, retirez le profil bootstrap et les "
                    + "variables BOOTSTRAP_ADMIN_*, puis redémarrez avec le profil tp seul.", request.email());
        } else {
            log.info("Un ADMIN existe déjà : aucun compte n'a été créé ni modifié.");
        }
    }

    private String required(String variable) {
        String value = env.getProperty(variable);
        if (value == null || value.isEmpty()) {
            throw new IllegalStateException("Initialisation ADMIN arrêtée : la variable " + variable + " est absente");
        }
        return value;
    }
}
