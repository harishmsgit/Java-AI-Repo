package com.rpsp.plan.plan;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rpsp.plan.downstream.RpamClient;
import com.rpsp.plan.rules.PlanRulesEngine;
import com.rpsp.plan.rules.RuleViolationException;
import com.rpsp.plan.security.CurrentUser;

/** All plan business logic lives here (not in the BFF). */
@Service
public class PlanService {

    private static final Logger log = LoggerFactory.getLogger(PlanService.class);
    public static final Pattern PLAN_ID = Pattern.compile("PLN-[A-Z0-9]{8}");

    private final PlanRepository plans;
    private final PlanRulesEngine rules;
    private final RpamClient rpam;

    public PlanService(PlanRepository plans, PlanRulesEngine rules, RpamClient rpam) {
        this.plans = plans;
        this.rules = rules;
        this.rpam = rpam;
    }

    @Transactional(readOnly = true)
    public List<PlanDto> list(CurrentUser user) {
        // Row-level access from ccm-user-management: associates see all, TPA and FP only their employers.
        List<Plan> result = user.is("ASSOCIATE")
                ? plans.findAllByOrderByCreatedAtDesc()
                : plans.findByEmployerIdInOrderByCreatedAtDesc(user.employerIds());
        return result.stream().map(PlanDto::from).toList();
    }

    @Transactional(readOnly = true)
    public PlanDto get(String planId, CurrentUser user) {
        return PlanDto.from(load(planId, user));
    }

    @Transactional
    public PlanDto create(PlanDto request, CurrentUser user) {
        List<String> violations = rules.validate(request, user);
        if (!violations.isEmpty()) {
            throw new RuleViolationException(violations);
        }
        String firm = user.is("TPA") ? user.tpaFirmId()
                : (request.tpa() == null ? null : request.tpa().firmId());
        Plan plan = new Plan(newPlanId(),
                request.employer().employerId(),
                request.employer().legalName(),
                request.plan().name(),
                request.plan().type(),
                request.plan().effectiveDate(),
                request.contribution().employerMatchPct(),
                request.contribution().autoEnrollPct(),
                request.vesting().scheduleCode(),
                firm,
                user.userId());
        plan = plans.save(plan); // save() returns the managed entity; keep using that one

        // Send to the downstream system (RPAM). Simple version: try once, record the result.
        // Later: replace with an outbox table + retry job, or SQS.
        try {
            rpam.publishPlan(PlanDto.from(plan));
            plan.markDownstream("SENT");
        } catch (RuntimeException e) {
            log.warn("RPAM publish failed for {}: {}", plan.getPlanId(), e.getMessage());
            plan.markDownstream("FAILED");
        }
        return PlanDto.from(plan);
    }

    /** Loads a plan and applies row-level access: TPA and FP only see plans of employers they serve. */
    public Plan load(String planId, CurrentUser user) {
        if (planId == null || !PLAN_ID.matcher(planId).matches()) {
            throw new PlanNotFoundException(planId);
        }
        Plan plan = plans.findById(planId).orElseThrow(() -> new PlanNotFoundException(planId));
        if (!user.is("ASSOCIATE") && !user.employerIds().contains(plan.getEmployerId())) {
            throw new PlanNotFoundException(planId);
        }
        return plan;
    }

    private static String newPlanId() {
        return "PLN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }
}
