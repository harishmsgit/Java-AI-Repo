package com.drpp.plan.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;

/**
 * RestClients for RPSP-Plan-Domain-Service and ccm-user-management.
 * Token relay: the user's own Okta access token is forwarded, so both services see the same user.
 * In the local profile there is no token, so the dev headers are forwarded instead.
 */
@Configuration
public class RpspClientConfig {

    static final ClientHttpRequestInterceptor RELAY = (request, body, execution) -> {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) {
            request.getHeaders().setBearerAuth(jwt.getToken().getTokenValue());
        } else if (auth != null) {
            auth.getAuthorities().stream()
                    .map(a -> a.getAuthority().replace("ROLE_", ""))
                    .findFirst()
                    .ifPresent(role -> request.getHeaders().set("X-Dev-Role", role));
            if (!"local-dev-user".equals(auth.getName())) {
                request.getHeaders().set("X-Dev-User", auth.getName());
            }
        }
        return execution.execute(request, body);
    };

    @Bean
    RestClient rpspRestClient(RestClient.Builder builder, @Value("${rpsp.base-url}") String baseUrl) {
        return builder.clone().baseUrl(baseUrl).requestInterceptor(RELAY).build();
    }

    @Bean
    RestClient ccmRestClient(RestClient.Builder builder, @Value("${ccm.base-url}") String baseUrl) {
        return builder.clone().baseUrl(baseUrl).requestInterceptor(RELAY).build();
    }
}
