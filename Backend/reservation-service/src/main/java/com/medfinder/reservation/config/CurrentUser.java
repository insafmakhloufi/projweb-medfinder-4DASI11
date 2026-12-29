package com.medfinder.reservation.config;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Set;
import java.util.stream.Collectors;

/** L'utilisateur connecté, lu dans le jeton Keycloak. */
public record CurrentUser(String username, Set<String> authorities) {

    public static CurrentUser from(JwtAuthenticationToken auth) {
        return new CurrentUser(auth.getToken().getClaimAsString("preferred_username"),
                auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet()));
    }

    public boolean hasRole(String role) {
        return authorities.contains("ROLE_" + role);
    }
}
