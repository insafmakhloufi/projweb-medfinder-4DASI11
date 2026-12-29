package com.medfinder.pharmacy.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI pharmacyServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MedFinder — MS1 Pharmacy Service API")
                        .version("1.0.0")
                        .description("API REST de gestion des pharmacies, pharmacies de garde, "
                                + "recherche par proximité géographique et horaires d'ouverture (MySQL).")
                        .contact(new Contact()
                                .name("Ferdaous Oueslati — Groupe Gen Z (4DASI11)")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8081")
                                .description("Accès direct (pharmacy-service)"),
                        new Server()
                                .url("http://localhost:8086")
                                .description("Via API Gateway")))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Jeton JWT Keycloak (Bearer)")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }
}
