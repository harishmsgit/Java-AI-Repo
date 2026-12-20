package com.drpp.plan.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class SchemaMappingTest {

    private final SchemaMapping mapping = new SchemaMapping();
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void mapsUiPlanToRpspContract() {
        JsonNode ui = json.readTree("""
            {"employerId":"EMP-000001","employerName":"Acme Corp","planName":"Acme 401(k) Plan","planType":"401(k)",
             "effectiveDate":"2027-01-01","employerMatchPercent":4,"autoEnrollPercent":3,
             "vestingSchedule":"3-year cliff","id":"ignored-because-read-only"}
            """);

        JsonNode rpsp = mapping.toRpsp("Plan", ui);

        assertThat(rpsp.at("/employer/legalName").asString()).isEqualTo("Acme Corp");
        assertThat(rpsp.at("/employer/employerId").asString()).isEqualTo("EMP-000001");
        assertThat(rpsp.at("/plan/type").asString()).isEqualTo("K401");
        assertThat(rpsp.at("/vesting/scheduleCode").asString()).isEqualTo("CLIFF_3");
        assertThat(rpsp.at("/contribution/employerMatchPct").asInt()).isEqualTo(4);
        assertThat(rpsp.has("planId")).isFalse();
    }

    @Test
    void mapsRpspPlanBackToUi() {
        JsonNode rpsp = json.readTree("""
            {"planId":"PLN-1","employer":{"legalName":"Acme Corp"},
             "plan":{"name":"Acme 401(k) Plan","type":"K401","status":"ACTIVE","effectiveDate":"2027-01-01"},
             "contribution":{"employerMatchPct":4},"vesting":{"scheduleCode":"IMMEDIATE"}}
            """);

        JsonNode ui = mapping.toBff("Plan", rpsp);

        assertThat(ui.get("id").asString()).isEqualTo("PLN-1");
        assertThat(ui.get("planType").asString()).isEqualTo("401(k)");
        assertThat(ui.get("status").asString()).isEqualTo("Active");
        assertThat(ui.get("vestingSchedule").asString()).isEqualTo("Immediate");
    }

    @Test
    void rejectsMissingRequiredFieldAndBadEnum() {
        assertThatThrownBy(() -> mapping.toRpsp("Plan", json.readTree("{\"planName\":\"x\"}")))
                .isInstanceOf(MappingException.class);
        assertThatThrownBy(() -> mapping.toRpsp("AskRequest", json.readTree("{}")))
                .isInstanceOf(MappingException.class);
    }

    @Test
    void contractListsRolesPerOperation() {
        assertThat(mapping.rolesFor("createPlan")).containsExactlyInAnyOrder("TPA", "ASSOCIATE");
        assertThat(mapping.rolesFor("askPlanAssistant")).contains("FP");
    }
}
