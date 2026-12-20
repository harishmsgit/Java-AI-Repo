package com.ccm.user.security;

import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * The signed-in caller as Okta sees them.
 * subject = Okta user id ("sub"), email = custom "email" claim on the access token, tokenRole from "groups".
 */
public record Caller(String subject, String email, Optional<String> tokenRole) {

    public static Caller current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Optional<String> role = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst();
        if (auth instanceof JwtAuthenticationToken jwt) {
            return new Caller(jwt.getToken().getSubject(), jwt.getToken().getClaimAsString("email"), role);
        }
        String email = String.valueOf(auth.getPrincipal());
        return new Caller("local|" + email, email, role);
    }
}
