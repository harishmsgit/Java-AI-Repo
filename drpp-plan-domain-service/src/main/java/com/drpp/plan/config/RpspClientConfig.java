package com.drpp.plan.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;

/**
 * RestClient for RPSP-Plan-Domain-Service.
 * Token relay: the user's own Okta access token is forwarded, so RPSP sees the same user and roles.
 * In the local profile there is no token, so the dev role header is forwarded instead.
 */
@Configuration
public class RpspClientConfig {

    @Bean
    RestClient rpspRestClient(RestClient.Builder builder, @Value("${rpsp.base-url}") String baseUrl) {
        return builder
                .baseUrl(baseUrl)
                .requestInterceptor((request, body, execution) -> {
                    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                    if (auth instanceof JwtAuthenticationToken jwt) {
                        request.getHeaders().setBearerAuth(jwt.getToken().getTokenValue());
                    } else if (auth != null) {
                        auth.getAuthorities().stream()
                                .map(a -> a.getAuthority().replace("ROLE_", ""))
                                .findFirst()
                                .ifPresent(role -> request.getHeaders().set("X-Dev-Role", role));
                    }
                    return execution.execute(request, body);
                })
                .build();
    }
}
