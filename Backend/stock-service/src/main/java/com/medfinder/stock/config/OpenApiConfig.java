package com.medfinder.stock.config;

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
    public OpenAPI stockServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MedFinder — MS3 Stock Service API")
                        .version("1.0.0")
                        .description("API REST de gestion des stocks par pharmacie et réservation d'unités.")
                        .contact(new Contact()
                                .name("Jihed Khlifi — Groupe Gen Z (4DASI11)")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8083")
                                .description("Accès direct (stock-service)"),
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
