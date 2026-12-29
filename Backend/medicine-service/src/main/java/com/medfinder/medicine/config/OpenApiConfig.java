package com.medfinder.medicine.config;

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
    public OpenAPI medicineServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MedFinder — MS2 Medicine Service API")
                        .version("1.0.0")
                        .description("API REST du catalogue des médicaments, catégories et alternatives génériques.")
                        .contact(new Contact()
                                .name("Abdelhamid Ayadi — Groupe Gen Z (4DASI11)")))
                // Adresse relative : "Try it out" passe par la Gateway si Swagger est ouvert depuis la Gateway
                .servers(List.of(new Server().url("/").description("Adresse actuelle")))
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
