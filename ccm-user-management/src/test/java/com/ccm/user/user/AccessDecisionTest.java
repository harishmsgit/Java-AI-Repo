package com.ccm.user.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.ccm.user.employer.Employer;
import com.ccm.user.security.Caller;

class AccessDecisionTest {

    private static AppUser user(UserRole role, UserStatus status, boolean withEmployer) {
        AppUser u = new AppUser("USR-1", "a@b.test", "A", "B", role, role == UserRole.TPA ? "TPA-1" : null);
        u.changeStatus(status);
        if (withEmployer) {
            u.replaceEmployers(Set.of(new Employer("EMP-000001", "Acme")));
        }
        return u;
    }

    private static Caller caller(String role) {
        return new Caller("okta-sub-1", "a@b.test", Optional.ofNullable(role));
    }

    @Test
    void activeUserWithEmployerIsAllowed() {
        var d = UserAccessService.decide(caller("TPA"), user(UserRole.TPA, UserStatus.ACTIVE, true));
        assertThat(d.allowed()).isTrue();
        assertThat(d.user().employers()).hasSize(1);
    }

    @Test
    void unknownPendingSuspendedAndDisabledAreDenied() {
        assertThat(UserAccessService.decide(caller("TPA"), null).reason()).isEqualTo("USER_NOT_FOUND");
        assertThat(UserAccessService.decide(caller("TPA"), user(UserRole.TPA, UserStatus.PENDING_ACTIVATION, true)).reason())
                .isEqualTo("USER_PENDING_ACTIVATION");
        assertThat(UserAccessService.decide(caller("TPA"), user(UserRole.TPA, UserStatus.SUSPENDED, true)).allowed()).isFalse();
        assertThat(UserAccessService.decide(caller("TPA"), user(UserRole.TPA, UserStatus.DISABLED, true)).allowed()).isFalse();
    }

    @Test
    void oktaGroupMustMatchRecordedRole() {
        assertThat(UserAccessService.decide(caller("ASSOCIATE"), user(UserRole.FP, UserStatus.ACTIVE, true)).reason())
                .isEqualTo("ROLE_MISMATCH");
    }

    @Test
    void tpaOrFpNeedsAtLeastOneEmployerButAssociateDoesNot() {
        assertThat(UserAccessService.decide(caller("FP"), user(UserRole.FP, UserStatus.ACTIVE, false)).reason())
                .isEqualTo("NO_EMPLOYER_ACCESS");
        assertThat(UserAccessService.decide(caller("ASSOCIATE"), user(UserRole.ASSOCIATE, UserStatus.ACTIVE, false)).allowed())
                .isTrue();
    }
}
