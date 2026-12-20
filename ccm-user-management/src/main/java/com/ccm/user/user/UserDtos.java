package com.ccm.user.user;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.ccm.user.employer.Employer;

public final class UserDtos {

    private UserDtos() {
    }

    public record EmployerRef(String employerId, String legalName) {
        public static EmployerRef of(Employer e) {
            return new EmployerRef(e.getEmployerId(), e.getLegalName());
        }
    }

    public record UserView(String userId, String email, String firstName, String lastName, UserRole role,
                           UserStatus status, String tpaFirmId, Instant lastLoginAt, List<EmployerRef> employers) {
        public static UserView of(AppUser u) {
            return new UserView(u.getUserId(), u.getEmail(), u.getFirstName(), u.getLastName(), u.getRole(),
                    u.getStatus(), u.getTpaFirmId(), u.getLastLoginAt(),
                    u.getEmployers().stream().filter(Employer::isActive).map(EmployerRef::of)
                            .sorted(Comparator.comparing(EmployerRef::legalName)).toList());
        }
    }

    /**
     * The answer to "may this signed-in person use the platform, and for which employers?".
     * reason is a stable code the UI turns into a message: USER_NOT_FOUND, USER_PENDING_ACTIVATION,
     * USER_SUSPENDED, USER_DISABLED, ROLE_MISMATCH, NO_EMPLOYER_ACCESS.
     */
    public record AccessDecision(boolean allowed, String reason, UserView user) {
        static AccessDecision allow(AppUser u) {
            return new AccessDecision(true, null, UserView.of(u));
        }

        static AccessDecision deny(String reason, AppUser u) {
            return new AccessDecision(false, reason, u == null ? null : UserView.of(u));
        }
    }

    public record CreateUserRequest(@NotBlank @Email String email, @NotBlank String firstName,
                                    @NotBlank String lastName, @NotNull UserRole role, String tpaFirmId,
                                    Set<String> employerIds) {}

    public record StatusChangeRequest(@NotNull UserStatus status) {}

    public record EmployerAccessRequest(@NotNull Set<String> employerIds) {}

    public record CreateEmployerRequest(@NotBlank String legalName) {}
}
