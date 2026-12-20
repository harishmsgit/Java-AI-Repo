package com.rpsp.plan.rules;

import java.util.List;

import com.rpsp.plan.plan.PlanDto;
import com.rpsp.plan.security.CurrentUser;

/**
 * Business rules hook. Today: SimplePlanRulesEngine (plain Java).
 * Later: a DroolsPlanRulesEngine (business rules + dealer rules for TPA / FP / Associate)
 * implements this same interface, so nothing else in the service changes.
 */
public interface PlanRulesEngine {

    /** Returns human-readable rule violations; empty means the plan passes. */
    List<String> validate(PlanDto plan, CurrentUser user);
}
