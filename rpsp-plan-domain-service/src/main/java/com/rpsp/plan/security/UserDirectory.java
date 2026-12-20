package com.rpsp.plan.security;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;

/**
 * Looks the caller up in ccm-user-management (GET /api/v1/users/me/access, same Okta token relayed),
 * caches the answer for 60 seconds per user, and refuses callers ccm does not allow.
 */
@Component
public class UserDirectory {

    private static final Duration TTL = Duration.ofSeconds(60);

    private record Cached(CurrentUser user, String deniedReason, Instant at) {}

    private final RestClient ccm;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public UserDirectory(@Qualifier("ccmRestClient") RestClient ccm) {
        this.ccm = ccm;
    }

    public CurrentUser current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String key = auth.getName() + "|" + auth.getAuthorities();
        Cached c = cache.get(key);
        if (c == null || c.at().plus(TTL).isBefore(Instant.now())) {
            c = lookup();
            cache.put(key, c);
        }
        if (c.user() == null) {
            throw new AccessDeniedException("User not allowed: " + c.deniedReason());
        }
        return c.user();
    }

    private Cached lookup() {
        JsonNode d = ccm.get().uri("/api/v1/users/me/access").retrieve().body(JsonNode.class);
        if (d == null || !d.path("allowed").asBoolean(false)) {
            return new Cached(null, d == null ? "NO_ANSWER" : d.path("reason").asString("UNKNOWN"), Instant.now());
        }
        JsonNode u = d.get("user");
        Set<String> employers = new HashSet<>();
        u.path("employers").forEach(e -> employers.add(e.path("employerId").asString()));
        String firm = u.path("tpaFirmId").isNull() ? null : u.path("tpaFirmId").asString(null);
        return new Cached(new CurrentUser(u.path("userId").asString(), Set.of(u.path("role").asString()),
                firm, Set.copyOf(employers)), null, Instant.now());
    }
}
