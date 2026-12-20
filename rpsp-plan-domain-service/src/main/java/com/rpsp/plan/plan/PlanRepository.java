package com.rpsp.plan.plan;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanRepository extends JpaRepository<Plan, String> {
    List<Plan> findByEmployerIdInOrderByCreatedAtDesc(java.util.Collection<String> employerIds);
    List<Plan> findAllByOrderByCreatedAtDesc();
}
