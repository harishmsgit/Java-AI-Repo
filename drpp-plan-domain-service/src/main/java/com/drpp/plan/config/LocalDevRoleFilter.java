package com.drpp.plan.config;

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

/** Used only with the "local" profile so you can try the app before Okta is set up. */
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
        var auth = new UsernamePasswordAuthenticationToken(
                user == null || user.isBlank() ? "local-dev-user" : user, "n/a",
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
        chain.doFilter(req, res);
    }
}
