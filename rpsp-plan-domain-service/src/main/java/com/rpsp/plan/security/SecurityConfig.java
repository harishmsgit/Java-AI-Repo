package com.rpsp.plan.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

/**
 * RPSP validates the same Okta access token the BFF relays (token relay), so the user's roles
 * are checked again here. Never trust the BFF alone.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    static final Map<String, String> GROUP_TO_ROLE = Map.of(
            "RP_TPA", "ROLE_TPA",
            "RP_FP", "ROLE_FP",
            "RP_ASSOCIATE", "ROLE_ASSOCIATE");

    @Bean
    @Profile("!local")
    SecurityFilterChain oktaJwtChain(HttpSecurity http) throws Exception {
        http
            .csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(oktaGroupsConverter())));
        return http.build();
    }

    @Bean
    @Profile("local")
    SecurityFilterChain localDevChain(HttpSecurity http) throws Exception {
        http
            .csrf(c -> c.disable())
            .authorizeHttpRequests(a -> a.anyRequest().permitAll())
            .addFilterBefore(new LocalDevRoleFilter(), AnonymousAuthenticationFilter.class);
        return http.build();
    }

    static Converter<Jwt, AbstractAuthenticationToken> oktaGroupsConverter() {
        return jwt -> {
            List<String> groups = jwt.getClaimAsStringList("groups");
            Collection<GrantedAuthority> authorities = groups == null ? List.of() : groups.stream()
                    .map(GROUP_TO_ROLE::get)
                    .filter(r -> r != null)
                    .map(r -> (GrantedAuthority) new SimpleGrantedAuthority(r))
                    .toList();
            return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
        };
    }
}
