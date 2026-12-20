package com.ccm.user.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ccm.user.employer.Employer;
import com.ccm.user.employer.EmployerRepository;
import com.ccm.user.security.Caller;
import com.ccm.user.user.UserAccessService;
import com.ccm.user.user.UserDtos.AccessDecision;
import com.ccm.user.user.UserDtos.CreateEmployerRequest;
import com.ccm.user.user.UserDtos.CreateUserRequest;
import com.ccm.user.user.UserDtos.EmployerAccessRequest;
import com.ccm.user.user.UserDtos.EmployerRef;
import com.ccm.user.user.UserDtos.StatusChangeRequest;
import com.ccm.user.user.UserDtos.UserView;

@RestController
@RequestMapping("/api/v1")
public class UserController {

    private final UserAccessService service;
    private final EmployerRepository employers;

    public UserController(UserAccessService service, EmployerRepository employers) {
        this.service = service;
        this.employers = employers;
    }

    // ---------- the signed-in user ----------

    /** Called by the BFF right after Okta sign-in. Links the Okta account and records the login. */
    @PostMapping("/users/me/login-check")
    public AccessDecision loginCheck() {
        return service.loginCheck(Caller.current());
    }

    /** Read-only access check, called by the BFF and RPSP on each request (cached by them for 60 seconds). */
    @GetMapping("/users/me/access")
    public AccessDecision access() {
        return service.access(Caller.current());
    }

    // ---------- administration: associates only ----------

    @GetMapping("/users")
    @PreAuthorize("hasRole('ASSOCIATE')")
    public List<UserView> list() {
        return service.list().stream().map(UserView::of).toList();
    }

    @GetMapping("/users/{userId}")
    @PreAuthorize("hasRole('ASSOCIATE')")
    public UserView get(@PathVariable String userId) {
        return UserView.of(service.get(userId));
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ASSOCIATE')")
    public UserView create(@Valid @RequestBody CreateUserRequest request) {
        return UserView.of(service.create(request));
    }

    @PatchMapping("/users/{userId}/status")
    @PreAuthorize("hasRole('ASSOCIATE')")
    public UserView changeStatus(@PathVariable String userId, @Valid @RequestBody StatusChangeRequest request) {
        return UserView.of(service.changeStatus(userId, request.status()));
    }

    @PutMapping("/users/{userId}/employers")
    @PreAuthorize("hasRole('ASSOCIATE')")
    public UserView replaceEmployers(@PathVariable String userId, @Valid @RequestBody EmployerAccessRequest request) {
        return UserView.of(service.replaceEmployers(userId, request.employerIds()));
    }

    @GetMapping("/employers")
    @PreAuthorize("hasRole('ASSOCIATE')")
    public List<EmployerRef> listEmployers() {
        return employers.findAll().stream().map(e -> new EmployerRef(e.getEmployerId(), e.getLegalName())).toList();
    }

    @PostMapping("/employers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ASSOCIATE')")
    public EmployerRef createEmployer(@Valid @RequestBody CreateEmployerRequest request) {
        String id = "EMP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        Employer e = employers.save(new Employer(id, request.legalName()));
        return new EmployerRef(e.getEmployerId(), e.getLegalName());
    }
}
