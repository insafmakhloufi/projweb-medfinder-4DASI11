package com.medfinder.pharmacy.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${app.security.enabled:true}")
    private boolean securityEnabled;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        if (!securityEnabled) {
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            return http.build();
        }

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/actuator/health",
                                "/actuator/info",
                                "/actuator/refresh",
                                "/api/v1/pharmacies/helloPH",
                                "/api/v1/pharmacies/test-circuit-breaker"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/pharmacies/**")
                        .hasAnyRole("PATIENT", "PHARMACIST", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/pharmacies")
                        .hasAnyRole("PHARMACIST", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/pharmacies/*")
                        .hasAnyRole("PHARMACIST", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/pharmacies/*")
                        .hasAnyRole("PHARMACIST", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/pharmacies/*")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/pharmacies/*/schedules")
                        .hasAnyRole("PHARMACIST", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/pharmacies/*/schedules/*")
                        .hasAnyRole("PHARMACIST", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/pharmacies/*/schedules/*")
                        .hasAnyRole("PHARMACIST", "ADMIN")
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
        return converter;
    }
}
