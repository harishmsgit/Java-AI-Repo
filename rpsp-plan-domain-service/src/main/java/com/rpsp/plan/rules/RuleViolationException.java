package com.rpsp.plan.rules;

import java.util.List;

public class RuleViolationException extends RuntimeException {
    private final List<String> violations;

    public RuleViolationException(List<String> violations) {
        super(String.join(" ", violations));
        this.violations = List.copyOf(violations);
    }

    public List<String> violations() {
        return violations;
    }
}
