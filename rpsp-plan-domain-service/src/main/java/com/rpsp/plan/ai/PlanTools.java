package com.rpsp.plan.ai;

import org.springframework.ai.tool.annotation.Tool;

import com.rpsp.plan.plan.PlanDto;

/**
 * Tool calling: the model can ask for the plan's live settings (from the database) instead of
 * guessing from documents. Created per request and bound to ONE plan, so the model cannot read
 * any other plan.
 */
public class PlanTools {

    private final PlanDto plan;

    public PlanTools(PlanDto plan) {
        this.plan = plan;
    }

    public record PlanSettings(String planName, String planType, String employerMatchPct,
                               String autoEnrollPct, String vestingSchedule, String effectiveDate) {}

    @Tool(description = "Get the current settings of this retirement plan from the system of record: "
            + "plan type, employer match percent, auto-enrollment percent, vesting schedule and effective date.")
    public PlanSettings getCurrentPlanSettings() {
        return new PlanSettings(
                plan.plan().name(),
                plan.plan().type().name(),
                String.valueOf(plan.contribution().employerMatchPct()),
                String.valueOf(plan.contribution().autoEnrollPct()),
                plan.vesting().scheduleCode().name(),
                plan.plan().effectiveDate().toString());
    }
}
