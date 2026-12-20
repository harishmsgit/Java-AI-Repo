package com.rpsp.plan.plan;

public class PlanNotFoundException extends RuntimeException {
    public PlanNotFoundException(String planId) {
        super("Plan not found: " + planId);
    }
}
