package com.ccm.user.user;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ccm.user.employer.Employer;
import com.ccm.user.employer.EmployerRepository;
import com.ccm.user.security.Caller;
import com.ccm.user.user.UserDtos.AccessDecision;
import com.ccm.user.user.UserDtos.CreateUserRequest;

/** The login gate and user administration. */
@Service
public class UserAccessService {

    private final AppUserRepository users;
    private final EmployerRepository employers;

    public UserAccessService(AppUserRepository users, EmployerRepository employers) {
        this.users = users;
        this.employers = employers;
    }

    /** Read-only check, used by the BFF and RPSP on every call (they cache it briefly). */
    @Transactional(readOnly = true)
    public AccessDecision access(Caller caller) {
        return withAllEmployersForAssociates(decide(caller, find(caller).orElse(null)));
    }

    /** Called once when the user signs in: same check, links the Okta account and records the login. */
    @Transactional
    public AccessDecision loginCheck(Caller caller) {
        AppUser user = find(caller).orElse(null);
        AccessDecision decision = decide(caller, user);
        if (decision.allowed()) {
            user.bindOktaSubject(caller.subject());
            user.recordLogin();
        }
        return withAllEmployersForAssociates(decision);
    }

    /** Associates work across every employer, so they get the full active list. */
    private AccessDecision withAllEmployersForAssociates(AccessDecision d) {
        if (!d.allowed() || d.user().role() != UserRole.ASSOCIATE) {
            return d;
        }
        var all = employers.findAll().stream().filter(Employer::isActive)
                .map(e -> new UserDtos.EmployerRef(e.getEmployerId(), e.getLegalName()))
                .sorted(java.util.Comparator.comparing(UserDtos.EmployerRef::legalName)).toList();
        var u = d.user();
        return new AccessDecision(true, null, new UserDtos.UserView(u.userId(), u.email(), u.firstName(),
                u.lastName(), u.role(), u.status(), u.tpaFirmId(), u.lastLoginAt(), all));
    }

    static AccessDecision decide(Caller caller, AppUser user) {
        if (user == null) {
            return AccessDecision.deny("USER_NOT_FOUND", null);
        }
        switch (user.getStatus()) {
            case PENDING_ACTIVATION -> { return AccessDecision.deny("USER_PENDING_ACTIVATION", user); }
            case SUSPENDED -> { return AccessDecision.deny("USER_SUSPENDED", user); }
            case DISABLED -> { return AccessDecision.deny("USER_DISABLED", user); }
            case ACTIVE -> { }
        }
        // The Okta group must agree with the role recorded here; otherwise someone's groups are wrong.
        if (caller.tokenRole().isPresent() && !caller.tokenRole().get().equals(user.getRole().name())) {
            return AccessDecision.deny("ROLE_MISMATCH", user);
        }
        if (user.getRole() != UserRole.ASSOCIATE && user.getEmployers().stream().noneMatch(Employer::isActive)) {
            return AccessDecision.deny("NO_EMPLOYER_ACCESS", user);
        }
        return AccessDecision.allow(user);
    }

    private Optional<AppUser> find(Caller caller) {
        Optional<AppUser> bySubject = users.findByOktaSubject(caller.subject());
        if (bySubject.isPresent() || caller.email() == null) {
            return bySubject;
        }
        // First sign-in: match the invited user by email, but never re-link an account bound to someone else.
        return users.findByEmailIgnoreCase(caller.email())
                .filter(u -> u.getOktaSubject() == null || u.getOktaSubject().equals(caller.subject()));
    }

    // ---------- administration (ASSOCIATE only, enforced in the controller) ----------

    @Transactional(readOnly = true)
    public List<AppUser> list() {
        return users.findAllByOrderByLastNameAscFirstNameAsc();
    }

    @Transactional(readOnly = true)
    public AppUser get(String userId) {
        return users.findById(userId).orElseThrow(() -> new NotFoundException("User not found: " + userId));
    }

    @Transactional
    public AppUser create(CreateUserRequest req) {
        if (users.findByEmailIgnoreCase(req.email()).isPresent()) {
            throw new ConflictException("A user with this email already exists.");
        }
        if (req.role() == UserRole.TPA && (req.tpaFirmId() == null || req.tpaFirmId().isBlank())) {
            throw new ConflictException("A TPA user needs a TPA firm id.");
        }
        String id = "USR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        AppUser user = new AppUser(id, req.email(), req.firstName(), req.lastName(), req.role(), req.tpaFirmId());
        user.replaceEmployers(resolve(req.employerIds()));
        return users.save(user);
    }

    @Transactional
    public AppUser changeStatus(String userId, UserStatus status) {
        AppUser user = get(userId);
        user.changeStatus(status);
        return user;
    }

    @Transactional
    public AppUser replaceEmployers(String userId, Set<String> employerIds) {
        AppUser user = get(userId);
        user.replaceEmployers(resolve(employerIds));
        return user;
    }

    private Set<Employer> resolve(Set<String> employerIds) {
        Set<Employer> result = new HashSet<>();
        if (employerIds != null) {
            for (String id : employerIds) {
                result.add(employers.findById(id).orElseThrow(() -> new NotFoundException("Employer not found: " + id)));
            }
        }
        return result;
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) { super(message); }
    }

    public static class ConflictException extends RuntimeException {
        public ConflictException(String message) { super(message); }
    }
}
