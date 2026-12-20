package com.rpsp.plan.ai;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

/**
 * The AI building blocks, in one place:
 *  1. ChatModel + EmbeddingModel   chosen by config: Bedrock on AWS, Ollama locally (spring.ai.model.*)
 *  2. VectorStore                  pgvector table in RPSP-SQL
 *  3. Prompt templates             src/main/resources/prompts/*.st
 *  4. RAG                          QuestionAnswerAdvisor (retrieve top-k chunks for this plan, add to prompt)
 *  5. Chat memory                  MessageChatMemoryAdvisor, stored in Postgres (JDBC repository)
 *  6. Guardrails                   PromptGuard (input), SafeGuardAdvisor (blocked topics), AnswerPolicy (output)
 *  7. Tool calling                 PlanTools (@Tool) lets the model read the plan's own settings
 *  8. Structured output            PlanFeatureExtractor (.entity(Record.class))
 *  9. Observability                Spring AI Micrometer metrics at /actuator/prometheus
 * 10. Evaluation                   RagEvaluationIT (RelevancyEvaluator), run on demand
 */
@Configuration
public class AiConfig {

    @Bean
    ChatClient planAssistantChatClient(ChatClient.Builder builder,
                                       VectorStore vectorStore,
                                       ChatMemory chatMemory,
                                       @Value("classpath:prompts/plan-assistant-system.st") Resource systemPrompt,
                                       @Value("classpath:prompts/rag-context.st") Resource ragPrompt,
                                       @Value("${app.ai.rag.top-k:4}") int topK,
                                       @Value("${app.ai.rag.similarity-threshold:0.5}") double threshold) {
        return builder
                .defaultSystem(systemPrompt)
                .defaultAdvisors(
                        SafeGuardAdvisor.builder()
                                .sensitiveWords(List.of("guaranteed return", "insider", "front-run"))
                                .failureResponse("I can't help with that topic. Please contact your plan administrator.")
                                .order(0)
                                .build(),
                        MessageChatMemoryAdvisor.builder(chatMemory).order(10).build(),
                        QuestionAnswerAdvisor.builder(vectorStore)
                                .searchRequest(SearchRequest.builder().topK(topK).similarityThreshold(threshold).build())
                                .promptTemplate(new PromptTemplate(ragPrompt))
                                .order(20)
                                .build(),
                        new SimpleLoggerAdvisor())
                .build();
    }

    /** No RAG, no memory: used for one-shot structured extraction. */
    @Bean
    ChatClient extractionChatClient(ChatClient.Builder builder) {
        return builder.build();
    }
}
