package com.groupeisi.tprest.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Refuse de démarrer si un réglage indispensable manque ou est vide. Ce contrôle est nécessaire :
 * lors de la liaison de spring.datasource.*, Spring Boot conserve le texte "${DB_PASSWORD}" si la
 * variable est absente, et un serveur PostgreSQL configuré en "trust" accepterait la connexion.
 */
@Configuration
public class RequiredSettings {

    /** Propriété Spring -> variable d'environnement à citer dans le message. */
    private static final Map<String, String> REQUIRED = new LinkedHashMap<>();

    static {
        REQUIRED.put("spring.datasource.url", "DB_URL");
        REQUIRED.put("spring.datasource.username", "DB_USERNAME");
        REQUIRED.put("spring.datasource.password", "DB_PASSWORD");
        REQUIRED.put("app.jwt.secret-base64", "JWT_SECRET_BASE64");
        REQUIRED.put("app.jwt.ttl-seconds", "JWT_TTL_SECONDS");
    }

    /** Exécuté avant la création de tout bean, donc avant la connexion à la base. */
    @Bean
    public static BeanFactoryPostProcessor requiredSettingsCheck(Environment environment) {
        return beanFactory -> check(environment);
    }

    public static void check(Environment environment) {
        REQUIRED.forEach((property, variable) -> {
            String value;
            try {
                value = environment.getProperty(property);
            } catch (IllegalArgumentException e) { // ${VARIABLE} non résolue
                value = null;
            }
            if (value == null || value.isBlank() || value.contains("${")) {
                throw new IllegalStateException("Démarrage refusé : la variable d'environnement " + variable
                        + " est absente ou vide");
            }
        });
    }
}
