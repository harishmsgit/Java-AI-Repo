package com.drpp.plan.session;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;

/**
 * Login gate backed by ccm-user-management, the user source of truth.
 * Okta says who the user is; ccm says whether they may use the platform and for which employers.
 */
@Component
public class UserAccessGate {

    private static final Duration TTL = Duration.ofSeconds(60);

    public record Access(JsonNode decision, Instant at) {
        public boolean allowed() {
            return decision != null && decision.path("allowed").asBoolean(false);
        }

        public String reason() {
            return decision == null ? "NO_ANSWER" : decision.path("reason").asString("UNKNOWN");
        }

        public String role() {
            return decision.path("user").path("role").asString();
        }

        /** employerId -> legal name for the employers this user may work with. */
        public Map<String, String> employers() {
            Map<String, String> result = new java.util.LinkedHashMap<>();
            decision.path("user").path("employers")
                    .forEach(e -> result.put(e.path("employerId").asString(), e.path("legalName").asString()));
            return result;
        }
    }

    private final RestClient ccm;
    private final Map<String, Access> cache = new ConcurrentHashMap<>();

    public UserAccessGate(@Qualifier("ccmRestClient") RestClient ccm) {
        this.ccm = ccm;
    }

    /** Right after sign-in: full check in ccm (links the Okta account, records the login). */
    public JsonNode loginCheck(Authentication auth) {
        JsonNode decision = ccm.post().uri("/api/v1/users/me/login-check").retrieve().body(JsonNode.class);
        cache.put(key(auth), new Access(decision, Instant.now()));
        return decision;
    }

    /** Every other call: cached check; refuses users ccm does not allow. */
    public Access require(Authentication auth) {
        Access a = cache.get(key(auth));
        if (a == null || a.at().plus(TTL).isBefore(Instant.now())) {
            a = new Access(ccm.get().uri("/api/v1/users/me/access").retrieve().body(JsonNode.class), Instant.now());
            cache.put(key(auth), a);
        }
        if (!a.allowed()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, a.reason());
        }
        return a;
    }

    private static String key(Authentication auth) {
        return auth.getName() + "|" + auth.getAuthorities();
    }

    static Set<String> ids(Access a) {
        return new HashSet<>(a.employers().keySet());
    }
}
