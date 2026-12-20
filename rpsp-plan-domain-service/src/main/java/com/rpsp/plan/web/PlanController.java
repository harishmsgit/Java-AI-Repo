package com.rpsp.plan.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.rpsp.plan.plan.PlanDto;
import com.rpsp.plan.plan.PlanService;
import com.rpsp.plan.security.UserDirectory;

/** Roles here must match the "roles" of each operation in schemaMapping.json (checked by ContractTest). */
@RestController
@RequestMapping("/api/v1/plans")
public class PlanController {

    private final PlanService planService;
    private final UserDirectory users;

    public PlanController(PlanService planService, UserDirectory users) {
        this.planService = planService;
        this.users = users;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TPA','FP','ASSOCIATE')")
    public List<PlanDto> list() {
        return planService.list(users.current());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TPA','FP','ASSOCIATE')")
    public PlanDto get(@PathVariable String id) {
        return planService.get(id, users.current());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TPA','ASSOCIATE')")
    public PlanDto create(@Valid @RequestBody PlanDto plan) {
        return planService.create(plan, users.current());
    }
}
