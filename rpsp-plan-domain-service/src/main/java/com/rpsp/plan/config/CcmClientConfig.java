package com.rpsp.plan.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;

/** RestClient for ccm-user-management. Relays the caller's Okta token (or the dev headers locally). */
@Configuration
public class CcmClientConfig {

    @Bean
    RestClient ccmRestClient(RestClient.Builder builder, @Value("${ccm.base-url}") String baseUrl) {
        return builder.clone()
                .baseUrl(baseUrl)
                .requestInterceptor((request, body, execution) -> {
                    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                    if (auth instanceof JwtAuthenticationToken jwt) {
                        request.getHeaders().setBearerAuth(jwt.getToken().getTokenValue());
                    } else if (auth != null) {
                        auth.getAuthorities().stream().findFirst().ifPresent(a ->
                                request.getHeaders().set("X-Dev-Role", a.getAuthority().replace("ROLE_", "")));
                        if (!"local-dev-user".equals(auth.getName())) {
                            request.getHeaders().set("X-Dev-User", auth.getName());
                        }
                    }
                    return execution.execute(request, body);
                })
                .build();
    }
}
