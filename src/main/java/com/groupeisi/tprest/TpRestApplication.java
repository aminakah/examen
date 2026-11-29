package com.groupeisi.tprest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Point d'entrée. L'auto-configuration UserDetailsService est exclue : l'authentification
 * passe uniquement par JWT (pas d'utilisateur en mémoire ni de mot de passe généré).
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class TpRestApplication {

    public static void main(String[] args) {
        SpringApplication.run(TpRestApplication.class, args);
    }
}
