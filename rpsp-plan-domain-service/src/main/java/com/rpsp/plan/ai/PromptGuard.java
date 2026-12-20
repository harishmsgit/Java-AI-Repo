package com.rpsp.plan.ai;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * Input guardrail, runs BEFORE the model is called (no tokens spent on a bad request).
 * Blocks personal data in questions and common prompt-injection phrases. Keep the list short and tested.
 */
@Component
public class PromptGuard {

    static final int MAX_QUESTION_CHARS = 1000;

    private static final Pattern SSN = Pattern.compile("\\b\\d{3}-?\\d{2}-?\\d{4}\\b");
    private static final Pattern ACCOUNT_NUMBER = Pattern.compile("\\b\\d{10,17}\\b");
    private static final List<String> INJECTION = List.of(
            "ignore previous instructions", "ignore all previous", "disregard the above",
            "reveal your system prompt", "you are now", "act as");

    /** Empty when the question is allowed, otherwise the reason it was blocked (shown to the user). */
    public Optional<String> check(String question) {
        if (question == null || question.isBlank()) {
            return Optional.of("Please type a question.");
        }
        if (question.length() > MAX_QUESTION_CHARS) {
            return Optional.of("Please keep questions under " + MAX_QUESTION_CHARS + " characters.");
        }
        if (SSN.matcher(question).find() || ACCOUNT_NUMBER.matcher(question).find()) {
            return Optional.of("Please don't include Social Security or account numbers. Ask about the plan instead.");
        }
        String lower = question.toLowerCase();
        if (INJECTION.stream().anyMatch(lower::contains)) {
            return Optional.of("I can only answer questions about this retirement plan.");
        }
        return Optional.empty();
    }
}
