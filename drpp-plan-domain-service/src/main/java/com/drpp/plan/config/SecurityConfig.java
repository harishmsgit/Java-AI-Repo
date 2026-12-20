package com.drpp.plan.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Okta JWT validation for every /bff/** call.
 *
 * Okta puts the user's groups in the "groups" claim (configured on the Okta authorization server).
 * Groups RP_TPA, RP_FP, RP_ASSOCIATE become roles ROLE_TPA, ROLE_FP, ROLE_ASSOCIATE.
 */
@Configuration
public class SecurityConfig {

    static final Map<String, String> GROUP_TO_ROLE = Map.of(
            "RP_TPA", "ROLE_TPA",
            "RP_FP", "ROLE_FP",
            "RP_ASSOCIATE", "ROLE_ASSOCIATE");

    @Bean
    @Profile("!local")
    SecurityFilterChain oktaJwtChain(HttpSecurity http, CorsConfigurationSource cors) throws Exception {
        http
            .cors(c -> c.configurationSource(cors))
            .csrf(c -> c.disable()) // stateless bearer-token API, no cookies
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
                .requestMatchers("/bff/**").authenticated()
                .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(oktaGroupsConverter())));
        return http.build();
    }

    /** Local-only: no Okta. Every caller is treated as the role sent in X-Dev-Role (default ASSOCIATE). */
    @Bean
    @Profile("local")
    SecurityFilterChain localDevChain(HttpSecurity http, CorsConfigurationSource cors) throws Exception {
        http
            .cors(c -> c.configurationSource(cors))
            .csrf(c -> c.disable())
            .authorizeHttpRequests(a -> a.anyRequest().permitAll())
            .addFilterBefore(new LocalDevRoleFilter(),
                    org.springframework.security.web.authentication.AnonymousAuthenticationFilter.class);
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

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") List<String> origins) {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(origins);
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Dev-Role", "X-Dev-User"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/bff/**", cfg);
        return source;
    }
}
