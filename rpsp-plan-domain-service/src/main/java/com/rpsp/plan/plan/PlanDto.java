package com.rpsp.plan.plan;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * RPSP's side of schemaMapping.json (the "rpsp" paths). Nested on purpose: it is the domain shape,
 * the BFF flattens it for the UI.
 */
public record PlanDto(
        String planId,
        @NotNull @Valid Employer employer,
        @NotNull @Valid PlanInfo plan,
        @NotNull @Valid Contribution contribution,
        @NotNull @Valid Vesting vesting,
        Tpa tpa) {

    public record Employer(@NotBlank String employerId, @NotBlank String legalName) {}

    public record PlanInfo(@NotBlank String name, @NotNull PlanType type, PlanStatus status,
                           @NotNull LocalDate effectiveDate) {}

    public record Contribution(@NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal employerMatchPct,
                               @DecimalMin("0") @DecimalMax("100") BigDecimal autoEnrollPct) {}

    public record Vesting(@NotNull VestingSchedule scheduleCode) {}

    public record Tpa(String firmId) {}

    public static PlanDto from(Plan p) {
        return new PlanDto(
                p.getPlanId(),
                new Employer(p.getEmployerId(), p.getEmployerLegalName()),
                new PlanInfo(p.getPlanName(), p.getPlanType(), p.getStatus(), p.getEffectiveDate()),
                new Contribution(p.getEmployerMatchPct(), p.getAutoEnrollPct()),
                new Vesting(p.getVestingSchedule()),
                new Tpa(p.getTpaFirmId()));
    }
}
