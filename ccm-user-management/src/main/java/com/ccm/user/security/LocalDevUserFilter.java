package com.ccm.user.security;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * "local" profile only. X-Dev-Role picks the role, X-Dev-User the email (defaults to the seeded user
 * for that role, see db/seed-local).
 */
class LocalDevUserFilter extends OncePerRequestFilter {

    private static final Set<String> ROLES = Set.of("TPA", "FP", "ASSOCIATE");
    private static final Map<String, String> DEFAULT_USER = Map.of(
            "TPA", "tpa@local.test", "FP", "fp@local.test", "ASSOCIATE", "associate@local.test");

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String role = req.getHeader("X-Dev-Role");
        if (role == null || !ROLES.contains(role)) {
            role = "ASSOCIATE";
        }
        String email = req.getHeader("X-Dev-User");
        if (email == null || email.isBlank()) {
            email = DEFAULT_USER.get(role);
        }
        var auth = new UsernamePasswordAuthenticationToken(new LocalDevPrincipal(email), "n/a",
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
        chain.doFilter(req, res);
    }

    record LocalDevPrincipal(String email) {
        @Override
        public String toString() {
            return email;
        }
    }
}
