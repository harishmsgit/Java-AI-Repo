package com.rpsp.plan.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AnswerPolicyTest {

    private final AnswerPolicy policy = new AnswerPolicy();

    @Test
    void refusesWhenNothingWasRetrieved() {
        assertThat(policy.apply("The match is 4%.", false)).isEqualTo(AnswerPolicy.NO_SOURCES);
    }

    @Test
    void masksSsnInAnswers() {
        assertThat(policy.apply("Participant 123-45-6789 is eligible.", true)).doesNotContain("123-45-6789");
    }

    @Test
    void safeFileNamesForFilterExpressions() {
        assertThat(DocumentIngestionService.safeName("Plan ' || 1==1.pdf")).doesNotContain("'").doesNotContain(" ");
    }
}
