package com.rpsp.plan.plan;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Table "plan" is created by RPSP-SQL (Flyway), not by Hibernate. */
@Entity
@Table(name = "plan")
public class Plan {

    @Id
    @Column(name = "plan_id")
    private String planId;

    @Column(name = "employer_id")
    private String employerId;

    @Column(name = "employer_legal_name", nullable = false)
    private String employerLegalName;

    @Column(name = "plan_name", nullable = false)
    private String planName;

    @Enumerated(EnumType.STRING)
    @Column(name = "plan_type", nullable = false)
    private PlanType planType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PlanStatus status;

    @Column(name = "effective_date", nullable = false)
    private LocalDate effectiveDate;

    @Column(name = "employer_match_pct", nullable = false)
    private BigDecimal employerMatchPct;

    @Column(name = "auto_enroll_pct")
    private BigDecimal autoEnrollPct;

    @Enumerated(EnumType.STRING)
    @Column(name = "vesting_schedule", nullable = false)
    private VestingSchedule vestingSchedule;

    @Column(name = "tpa_firm_id")
    private String tpaFirmId;

    @Column(name = "downstream_status", nullable = false)
    private String downstreamStatus;

    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Plan() {
    }

    public Plan(String planId, String employerId, String employerLegalName, String planName, PlanType planType, LocalDate effectiveDate,
                BigDecimal employerMatchPct, BigDecimal autoEnrollPct, VestingSchedule vestingSchedule,
                String tpaFirmId, String createdBy) {
        this.planId = planId;
        this.employerId = employerId;
        this.employerLegalName = employerLegalName;
        this.planName = planName;
        this.planType = planType;
        this.status = PlanStatus.ACTIVE;
        this.effectiveDate = effectiveDate;
        this.employerMatchPct = employerMatchPct;
        this.autoEnrollPct = autoEnrollPct;
        this.vestingSchedule = vestingSchedule;
        this.tpaFirmId = tpaFirmId;
        this.downstreamStatus = "PENDING";
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }

    public String getPlanId() { return planId; }
    public String getEmployerId() { return employerId; }
    public String getEmployerLegalName() { return employerLegalName; }
    public String getPlanName() { return planName; }
    public PlanType getPlanType() { return planType; }
    public PlanStatus getStatus() { return status; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public BigDecimal getEmployerMatchPct() { return employerMatchPct; }
    public BigDecimal getAutoEnrollPct() { return autoEnrollPct; }
    public VestingSchedule getVestingSchedule() { return vestingSchedule; }
    public String getTpaFirmId() { return tpaFirmId; }
    public String getDownstreamStatus() { return downstreamStatus; }
    public String getCreatedBy() { return createdBy; }

    public void markDownstream(String status) {
        this.downstreamStatus = status;
    }
}
