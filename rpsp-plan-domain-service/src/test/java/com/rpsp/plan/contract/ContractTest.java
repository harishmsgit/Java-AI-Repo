package com.rpsp.plan.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.access.prepost.PreAuthorize;

import com.rpsp.plan.ai.AskDto;
import com.rpsp.plan.rules.SimplePlanRulesEngineTest;
import com.rpsp.plan.web.AssistantController;
import com.rpsp.plan.web.PlanController;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Producer-side contract check: every "rpsp" path in schemaMapping.json must exist in RPSP's DTOs,
 * and every operation's roles must match the @PreAuthorize on the RPSP endpoint.
 * If this fails, the BFF and RPSP have drifted apart.
 */
class ContractTest {

    private final JsonMapper json = JsonMapper.builder().build();

    private JsonNode contract() throws Exception {
        try (InputStream in = new ClassPathResource("contracts/schemaMapping.json").getInputStream()) {
            return json.readTree(in);
        }
    }

    @Test
    void planFieldsExistInPlanDto() throws Exception {
        var plan = SimplePlanRulesEngineTest.plan(java.math.BigDecimal.valueOf(3));
        var withId = new com.rpsp.plan.plan.PlanDto("PLN-ABCDEFGH", plan.employer(),
                new com.rpsp.plan.plan.PlanDto.PlanInfo("n", plan.plan().type(),
                        com.rpsp.plan.plan.PlanStatus.ACTIVE, plan.plan().effectiveDate()),
                plan.contribution(), plan.vesting(), new com.rpsp.plan.plan.PlanDto.Tpa("TPA-1"));
        assertPathsExist("Plan", json.valueToTree(withId));
    }

    @Test
    void askFieldsExistInAskDtos() throws Exception {
        assertPathsExist("AskRequest", json.valueToTree(new AskDto.AskRequest(new AskDto.Query("q", "c"))));
        assertPathsExist("AskResponse", json.valueToTree(new AskDto.AskResponse(
                new AskDto.Answer("a", java.util.List.of(), "d", false, "c"))));
    }

    @Test
    void rolesMatchEndpointSecurity() throws Exception {
        JsonNode ops = contract().get("operations");
        assertRoles(ops, "listPlans", PlanController.class, "list");
        assertRoles(ops, "getPlan", PlanController.class, "get");
        assertRoles(ops, "createPlan", PlanController.class, "create");
        assertRoles(ops, "askPlanAssistant", AssistantController.class, "ask");
        assertRoles(ops, "uploadPlanDocument", AssistantController.class, "upload");
        assertRoles(ops, "extractPlanFeatures", AssistantController.class, "extract");
    }

    private void assertPathsExist(String model, JsonNode sample) throws Exception {
        for (JsonNode field : contract().get("models").get(model).get("fields")) {
            String pointer = "/" + field.get("rpsp").asString().replace('.', '/');
            assertThat(sample.at(pointer).isMissingNode())
                    .as("schemaMapping %s.%s missing in RPSP DTO", model, field.get("rpsp").asString())
                    .isFalse();
        }
    }

    private void assertRoles(JsonNode ops, String operation, Class<?> controller, String methodName) {
        Set<String> expected = new HashSet<>();
        ops.get(operation).get("roles").forEach(r -> expected.add(r.asString()));
        Method m = Arrays.stream(controller.getMethods()).filter(x -> x.getName().equals(methodName))
                .findFirst().orElseThrow();
        Matcher matcher = Pattern.compile("'([A-Z]+)'").matcher(m.getAnnotation(PreAuthorize.class).value());
        Set<String> actual = new HashSet<>();
        while (matcher.find()) {
            actual.add(matcher.group(1));
        }
        assertThat(actual).as("roles for %s", operation).isEqualTo(expected);
    }
}
