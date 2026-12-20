package com.rpsp.plan.downstream;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.rpsp.plan.plan.PlanDto;

/** Sends plan data to the downstream system RPAM-Plan-Service (Python / FastAPI). */
@Component
public class RpamClient {

    private final RestClient rpam;

    public RpamClient(@org.springframework.beans.factory.annotation.Qualifier("rpamRestClient") RestClient rpamRestClient) {
        this.rpam = rpamRestClient;
    }

    public void publishPlan(PlanDto plan) {
        Map<String, Object> body = Map.of(
                "plan_id", plan.planId(),
                "employer_name", plan.employer().legalName(),
                "plan_name", plan.plan().name(),
                "plan_type", plan.plan().type().name(),
                "effective_date", plan.plan().effectiveDate().toString(),
                "employer_match_pct", plan.contribution().employerMatchPct(),
                "vesting_schedule", plan.vesting().scheduleCode().name());
        rpam.put()
                .uri("/api/v1/plan-accounts/{planId}", plan.planId())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }
}
