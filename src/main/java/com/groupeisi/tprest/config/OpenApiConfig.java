package com.groupeisi.tprest.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Métadonnées OpenAPI et schéma de sécurité bearerAuth (HTTP, bearer, JWT). */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI tpOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("TP API REST sécurisée")
                        .description("Gestion des produits et des utilisateurs. Authentification par email et mot "
                                + "de passe, puis JWT (HS256) à coller dans « Authorize » sans le préfixe Bearer. "
                                + "Rôles : USER (lecture des produits) et ADMIN (tout).")
                        .version("1.0.0"))
                .components(new Components().addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("JWT obtenu via POST /api/auth/login")));
    }
}
