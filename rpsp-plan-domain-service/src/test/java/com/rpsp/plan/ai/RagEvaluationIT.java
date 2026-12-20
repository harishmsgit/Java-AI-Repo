package com.rpsp.plan.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * AI evaluation ("LLM as a judge"). Needs a running model, so it only runs when you ask:
 *   RUN_AI_EVAL=true mvn -Dtest=RagEvaluationIT test   (with docker compose up for Postgres + Ollama)
 * Add one test per real question your users ask; run it before changing prompts or models.
 */
@SpringBootTest
@ActiveProfiles("local")
@EnabledIfEnvironmentVariable(named = "RUN_AI_EVAL", matches = "true")
class RagEvaluationIT {

    @Autowired
    ChatClient.Builder chatClientBuilder;

    @Test
    void answerIsRelevantToRetrievedContext() {
        List<Document> context = List.of(new Document(
                "Section 4.2 Employer Match. The employer matches 100% of the first 4% of pay deferred."));
        String answer = "The employer matches 100% of the first 4% you contribute (Section 4.2).";

        EvaluationResponse result = new RelevancyEvaluator(chatClientBuilder)
                .evaluate(new EvaluationRequest("What is the employer match?", context, answer));

        assertThat(result.isPass()).isTrue();
    }
}
