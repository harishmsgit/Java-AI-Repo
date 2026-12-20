package com.rpsp.plan.security;

import java.util.Set;

/**
 * Who is calling, as recorded in ccm-user-management (the user source of truth):
 * role, TPA firm and the employers this user may work with. Built by UserDirectory.
 */
public record CurrentUser(String userId, Set<String> roles, String tpaFirmId, Set<String> employerIds) {

    public boolean is(String role) {
        return roles.contains(role);
    }

    /** The main role, used to tune the assistant's answer style. */
    public String primaryRole() {
        if (is("ASSOCIATE")) return "ASSOCIATE";
        if (is("TPA")) return "TPA";
        return "FP";
    }
}
