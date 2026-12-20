package com.rpsp.plan.ai;

import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/** Output guardrail, runs AFTER the model answers. */
@Component
public class AnswerPolicy {

    public static final String DISCLAIMER =
            "This answer is based on plan documents and is not investment, tax or legal advice.";
    public static final String NO_SOURCES =
            "I couldn't find this in the plan documents. Please check with your plan administrator.";

    private static final Pattern SSN = Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b");

    public String apply(String modelAnswer, boolean hadSources) {
        if (!hadSources || modelAnswer == null || modelAnswer.isBlank()) {
            return NO_SOURCES; // never let the model answer from general knowledge
        }
        return SSN.matcher(modelAnswer).replaceAll("***-**-****");
    }
}
