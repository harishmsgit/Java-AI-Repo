package com.rpsp.plan.rules;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.rpsp.plan.plan.PlanDto;
import com.rpsp.plan.plan.PlanType;
import com.rpsp.plan.security.CurrentUser;

/**
 * Example rules only. Confirm real rules with your compliance team before production.
 * These rules move to Drools (.drl files) in the rule-engine phase.
 */
@Component
public class SimplePlanRulesEngine implements PlanRulesEngine {

    private static final LocalDate AUTO_ENROLL_REQUIRED_FROM = LocalDate.of(2025, 1, 1);

    @Override
    public List<String> validate(PlanDto plan, CurrentUser user) {
        List<String> violations = new ArrayList<>();

        // Role rule: an FP can read plans and ask questions but cannot set up plans.
        if (user.is("FP") && !user.is("ASSOCIATE") && !user.is("TPA")) {
            violations.add("Financial professionals cannot create plans.");
        }
        // Role rule: a TPA must belong to a TPA firm.
        if (user.is("TPA") && !user.is("ASSOCIATE") && user.tpaFirmId() == null) {
            violations.add("TPA user has no TPA firm on their profile.");
        }
        // Access rule: TPA and FP can only set up plans for employers assigned to them in ccm-user-management.
        if (!user.is("ASSOCIATE") && !user.employerIds().contains(plan.employer().employerId())) {
            violations.add("You don't have access to employer " + plan.employer().employerId() + ".");
        }
        // Business rule (example, modelled on SECURE 2.0 auto-enrollment for new 401(k)/403(b) plans).
        boolean needsAutoEnroll = plan.plan().type() != PlanType.G457B
                && !plan.plan().effectiveDate().isBefore(AUTO_ENROLL_REQUIRED_FROM);
        BigDecimal autoEnroll = plan.contribution().autoEnrollPct();
        if (needsAutoEnroll && (autoEnroll == null
                || autoEnroll.compareTo(BigDecimal.valueOf(3)) < 0
                || autoEnroll.compareTo(BigDecimal.TEN) > 0)) {
            violations.add("New 401(k) and 403(b) plans need auto-enrollment between 3% and 10%.");
        }
        return violations;
    }
}
