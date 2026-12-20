package com.rpsp.plan.plan;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanRepository extends JpaRepository<Plan, String> {
    List<Plan> findByTpaFirmIdOrderByCreatedAtDesc(String tpaFirmId);
    List<Plan> findAllByOrderByCreatedAtDesc();
}
