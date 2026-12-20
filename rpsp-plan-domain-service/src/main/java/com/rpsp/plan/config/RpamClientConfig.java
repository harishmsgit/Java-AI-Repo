package com.rpsp.plan.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;

/**
 * Service-to-service call RPSP -> RPAM uses the Okta client-credentials flow.
 * The client id and secret are NOT in this repo: they come from AWS SSM via the
 * RPPM-External-Secrets Kubernetes secret, as env vars RPSP_TO_RPAM_CLIENT_ID / _SECRET.
 */
@Configuration
public class RpamClientConfig {

    static final String REGISTRATION_ID = "rpam";

    @Bean(name = "rpamRestClient")
    @Profile("!local")
    RestClient oauthRpamRestClient(RestClient.Builder builder,
                              @Value("${rpam.base-url}") String baseUrl,
                              ClientRegistrationRepository registrations,
                              OAuth2AuthorizedClientService clientService) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clientService);
        var oauth = new OAuth2ClientHttpRequestInterceptor(manager);
        oauth.setClientRegistrationIdResolver(request -> REGISTRATION_ID);
        oauth.setPrincipalResolver(request ->
                UsernamePasswordAuthenticationToken.unauthenticated("rpsp-plan-domain-service", null));
        return builder.clone().baseUrl(baseUrl).requestInterceptor(oauth).build();
    }

    /** Local: RPAM runs with AUTH_DISABLED=true, so no token is needed. */
    @Bean(name = "rpamRestClient")
    @Profile("local")
    RestClient localRpamRestClient(RestClient.Builder builder, @Value("${rpam.base-url}") String baseUrl) {
        return builder.clone().baseUrl(baseUrl).build();
    }
}
