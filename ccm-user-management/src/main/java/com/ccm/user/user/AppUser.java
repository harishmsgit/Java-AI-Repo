package com.ccm.user.user;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import com.ccm.user.employer.Employer;

/** A platform user. This table, not Okta, decides whether someone may use the platform. */
@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    @Column(name = "user_id")
    private String userId;

    @Column(name = "okta_subject", unique = true)
    private String oktaSubject;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatus status;

    @Column(name = "tpa_firm_id")
    private String tpaFirmId;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_employer_access",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "employer_id"))
    private Set<Employer> employers = new HashSet<>();

    protected AppUser() {
    }

    public AppUser(String userId, String email, String firstName, String lastName, UserRole role, String tpaFirmId) {
        this.userId = userId;
        this.email = email.toLowerCase();
        this.firstName = firstName;
        this.lastName = lastName;
        this.role = role;
        this.status = UserStatus.PENDING_ACTIVATION;
        this.tpaFirmId = tpaFirmId;
        this.createdAt = Instant.now();
    }

    public String getUserId() { return userId; }
    public String getOktaSubject() { return oktaSubject; }
    public String getEmail() { return email; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public UserRole getRole() { return role; }
    public UserStatus getStatus() { return status; }
    public String getTpaFirmId() { return tpaFirmId; }
    public Instant getLastLoginAt() { return lastLoginAt; }
    public Set<Employer> getEmployers() { return employers; }

    /** First successful sign-in links the Okta account to this user record. */
    public void bindOktaSubject(String subject) {
        if (this.oktaSubject == null) {
            this.oktaSubject = subject;
        }
    }

    public void recordLogin() {
        this.lastLoginAt = Instant.now();
    }

    public void changeStatus(UserStatus status) {
        this.status = status;
    }

    public void replaceEmployers(Set<Employer> employers) {
        this.employers.clear();
        this.employers.addAll(employers);
    }
}
