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

import tools.jackson.databind.JsonNode;

/**
 * Thin BFF: check the caller's role against the contract, map the body, call RPSP, map the answer back.
 * No business logic lives here; that belongs to RPSP-Plan-Domain-Service.
 */
@RestController
@RequestMapping("/bff/v1")
public class PlanBffController {

    private final RestClient rpsp;
    private final SchemaMapping mapping;

    public PlanBffController(RestClient rpspRestClient, SchemaMapping mapping) {
        this.rpsp = rpspRestClient;
        this.mapping = mapping;
    }

    @GetMapping("/me")
    public Object me(Authentication auth) {
        return java.util.Map.of(
                "user", auth.getName(),
                "roles", auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList(),
                "contractVersion", mapping.contractVersion());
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
    public JsonNode createPlan(@RequestBody JsonNode uiPlan, Authentication auth) {
        allow("createPlan", auth);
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

    /** Roles come from schemaMapping.json, so the contract is the one place that says who may call what. */
    private void allow(String operation, Authentication auth) {
        List<String> allowed = mapping.rolesFor(operation);
        boolean ok = auth != null && auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> allowed.contains(a.replace("ROLE_", "")));
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Role not allowed for " + operation);
        }
    }
}
