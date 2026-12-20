package com.rpsp.plan.security;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Who is calling. tpaFirmId comes from a custom Okta claim "tpa_firm_id" (assumption: add it to the
 * Okta access token for TPA users so they only see their own firm's plans).
 */
public record CurrentUser(String userId, Set<String> roles, String tpaFirmId) {

    public static CurrentUser fromContext() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Set<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(a -> a.replace("ROLE_", ""))
                .collect(Collectors.toSet());
        String firm = auth instanceof JwtAuthenticationToken jwt ? jwt.getToken().getClaimAsString("tpa_firm_id") : null;
        return new CurrentUser(auth.getName(), roles, firm);
    }

    public boolean is(String role) {
        return roles.contains(role);
    }

    /** The main role, used to tune the assistant's answer style. */
    public String primaryRole() {
        if (is("ASSOCIATE")) return "ASSOCIATE";
        if (is("TPA")) return "TPA";
        return "FP";
    }
}
