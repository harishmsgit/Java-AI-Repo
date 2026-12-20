package com.ccm.user.employer;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** An employer (plan sponsor) that offers a retirement plan to its employees. */
@Entity
@Table(name = "employer")
public class Employer {

    @Id
    @Column(name = "employer_id")
    private String employerId;

    @Column(name = "legal_name", nullable = false)
    private String legalName;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Employer() {
    }

    public Employer(String employerId, String legalName) {
        this.employerId = employerId;
        this.legalName = legalName;
        this.status = "ACTIVE";
        this.createdAt = Instant.now();
    }

    public String getEmployerId() { return employerId; }
    public String getLegalName() { return legalName; }
    public String getStatus() { return status; }
    public boolean isActive() { return "ACTIVE".equals(status); }
}
