package com.drpp.plan.web;

import java.io.IOException;
import java.util.List;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.drpp.plan.contract.SchemaMapping;
import com.drpp.plan.session.UserAccessGate;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Thin BFF: check the caller's role against the contract, map the body, call RPSP, map the answer back.
 * No business logic lives here; that belongs to RPSP-Plan-Domain-Service.
 */
@RestController
@RequestMapping("/bff/v1")
public class PlanBffController {

    private final RestClient rpsp;
    private final SchemaMapping mapping;
    private final UserAccessGate gate;

    public PlanBffController(@org.springframework.beans.factory.annotation.Qualifier("rpspRestClient") RestClient rpsp,
                             SchemaMapping mapping, UserAccessGate gate) {
        this.rpsp = rpsp;
        this.mapping = mapping;
        this.gate = gate;
    }

    /**
     * Step 1 after Okta sign-in. The UI calls this first; ccm-user-management decides whether the user
     * exists and is active, and returns their profile and the employers they may set up plans for.
     */
    @GetMapping("/session")
    public JsonNode session(Authentication auth) {
        JsonNode decision = gate.loginCheck(auth);
        if (decision instanceof ObjectNode o) {
            o.put("contractVersion", mapping.contractVersion());
        }
        return decision;
    }

    @GetMapping("/plans")
    public JsonNode listPlans(Authentication auth) {
        allow("listPlans", auth);
        JsonNode body = rpsp.get().uri("/api/v1/plans").retrieve().body(JsonNode.class);
        return mapping.toBffList("Plan", body);
    }

    @GetMapping("/plans/{id}")
    public JsonNode getPlan(@PathVariable String id, Authentication auth) {
        allow("getPlan", auth);
        JsonNode body = rpsp.get().uri("/api/v1/plans/{id}", id).retrieve().body(JsonNode.class);
        return mapping.toBff("Plan", body);
    }

    @PostMapping("/plans")
    public JsonNode createPlan(@RequestBody ObjectNode uiPlan, Authentication auth) {
        UserAccessGate.Access access = allow("createPlan", auth);
        // The employer must be one this user serves (from ccm); its legal name also comes from ccm.
        String employerId = uiPlan.path("employerId").asString("");
        if (!"ASSOCIATE".equals(access.role())) {
            String name = access.employers().get(employerId);
            if (name == null) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't have access to employer " + employerId);
            }
            uiPlan.put("employerName", name);
        } else if (!uiPlan.hasNonNull("employerName")) {
            uiPlan.put("employerName", access.employers().getOrDefault(employerId, employerId));
        }
        JsonNode body = rpsp.post().uri("/api/v1/plans")
                .contentType(MediaType.APPLICATION_JSON)
                .body(mapping.toRpsp("Plan", uiPlan))
                .retrieve().body(JsonNode.class);
        return mapping.toBff("Plan", body);
    }

    @PostMapping(path = "/plans/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public JsonNode uploadDocument(@PathVariable String id, @RequestParam("file") MultipartFile file,
                                   Authentication auth) throws IOException {
        allow("uploadPlanDocument", auth);
        return rpsp.post().uri("/api/v1/plans/{id}/documents", id)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipart(file))
                .retrieve().body(JsonNode.class);
    }

    @PostMapping(path = "/ai/extract-plan-features", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public JsonNode extractPlanFeatures(@RequestParam("file") MultipartFile file, Authentication auth) throws IOException {
        allow("extractPlanFeatures", auth);
        return rpsp.post().uri("/api/v1/ai/extract-plan-features")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipart(file))
                .retrieve().body(JsonNode.class);
    }

    @PostMapping("/plans/{id}/ask")
    public JsonNode ask(@PathVariable String id, @RequestBody JsonNode uiQuestion, Authentication auth) {
        allow("askPlanAssistant", auth);
        JsonNode body = rpsp.post().uri("/api/v1/plans/{id}/ask", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(mapping.toRpsp("AskRequest", uiQuestion))
                .retrieve().body(JsonNode.class);
        return mapping.toBff("AskResponse", body);
    }

    private static MultiValueMap<String, Object> multipart(MultipartFile file) throws IOException {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return file.getOriginalFilename();
            }
        });
        return form;
    }

    /**
     * Two checks on every call: ccm-user-management must allow the user (cached 60 seconds), and the
     * role must be listed for the operation in schemaMapping.json.
     */
    private UserAccessGate.Access allow(String operation, Authentication auth) {
        UserAccessGate.Access access = gate.require(auth);
        List<String> allowed = mapping.rolesFor(operation);
        boolean ok = auth != null && auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> allowed.contains(a.replace("ROLE_", "")));
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Role not allowed for " + operation);
        }
        return access;
    }
}
