package com.rpsp.plan.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rpsp.plan.plan.PlanDto;
import com.rpsp.plan.plan.PlanType;
import com.rpsp.plan.plan.VestingSchedule;
import com.rpsp.plan.security.CurrentUser;

public class SimplePlanRulesEngineTest {

    private final SimplePlanRulesEngine rules = new SimplePlanRulesEngine();

    public static PlanDto plan(BigDecimal autoEnroll) {
        return new PlanDto(null,
                new PlanDto.Employer("Acme Corp"),
                new PlanDto.PlanInfo("Acme 401(k)", PlanType.K401, null, LocalDate.of(2027, 1, 1)),
                new PlanDto.Contribution(BigDecimal.valueOf(4), autoEnroll),
                new PlanDto.Vesting(VestingSchedule.CLIFF_3),
                null);
    }

    @Test
    void associateCanCreateCompliantPlan() {
        var user = new CurrentUser("a1", Set.of("ASSOCIATE"), null);
        assertThat(rules.validate(plan(BigDecimal.valueOf(3)), user)).isEmpty();
    }

    @Test
    void newPlanNeedsAutoEnrollment() {
        var user = new CurrentUser("a1", Set.of("ASSOCIATE"), null);
        assertThat(rules.validate(plan(null), user)).hasSize(1);
    }

    @Test
    void fpCannotCreateAndTpaNeedsFirm() {
        assertThat(rules.validate(plan(BigDecimal.valueOf(3)), new CurrentUser("f1", Set.of("FP"), null))).isNotEmpty();
        assertThat(rules.validate(plan(BigDecimal.valueOf(3)), new CurrentUser("t1", Set.of("TPA"), null))).isNotEmpty();
        assertThat(rules.validate(plan(BigDecimal.valueOf(3)), new CurrentUser("t1", Set.of("TPA"), "TPA-001"))).isEmpty();
    }
}
