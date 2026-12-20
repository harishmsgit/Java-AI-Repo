package com.rpsp.plan.security;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** "local" profile only: act as the role in X-Dev-Role (default ASSOCIATE) and the user in X-Dev-User. */
class LocalDevRoleFilter extends OncePerRequestFilter {

    private static final Set<String> ROLES = Set.of("TPA", "FP", "ASSOCIATE");

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String role = req.getHeader("X-Dev-Role");
        if (role == null || !ROLES.contains(role)) {
            role = "ASSOCIATE";
        }
        String user = req.getHeader("X-Dev-User");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                user == null || user.isBlank() ? "local-dev-user" : user, "n/a", List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        chain.doFilter(req, res);
    }
}
