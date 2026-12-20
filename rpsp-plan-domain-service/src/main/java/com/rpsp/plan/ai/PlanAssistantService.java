package com.rpsp.plan.ai;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.rpsp.plan.ai.AskDto.Answer;
import com.rpsp.plan.ai.AskDto.AskResponse;
import com.rpsp.plan.ai.AskDto.Source;
import com.rpsp.plan.plan.PlanDto;
import com.rpsp.plan.plan.PlanService;
import com.rpsp.plan.security.CurrentUser;

/** The RAG flow: guard input -> retrieve plan chunks -> prompt + memory + tools -> guard output. */
@Service
public class PlanAssistantService {

    private final ChatClient chatClient;
    private final PlanService planService;
    private final PromptGuard promptGuard;
    private final AnswerPolicy answerPolicy;

    public PlanAssistantService(@Qualifier("planAssistantChatClient") ChatClient chatClient,
                                PlanService planService, PromptGuard promptGuard, AnswerPolicy answerPolicy) {
        this.chatClient = chatClient;
        this.planService = planService;
        this.promptGuard = promptGuard;
        this.answerPolicy = answerPolicy;
    }

    public AskResponse ask(String planId, String question, String conversationId, CurrentUser user) {
        // Access check first: throws 404 if the user cannot see this plan.
        PlanDto plan = PlanDto.from(planService.load(planId, user));
        String convId = conversationId == null || conversationId.isBlank()
                ? UUID.randomUUID().toString() : conversationId;

        Optional<String> blocked = promptGuard.check(question);
        if (blocked.isPresent()) {
            return new AskResponse(new Answer(blocked.get(), List.of(), AnswerPolicy.DISCLAIMER, true, convId));
        }

        ChatClientResponse response = chatClient.prompt()
                .system(s -> s.param("role", user.primaryRole()).param("planName", plan.plan().name()))
                .user(question)
                .advisors(a -> a
                        .param(ChatMemory.CONVERSATION_ID, convId)
                        // planId is validated by PlanService.load (pattern PLN-XXXXXXXX), safe to embed.
                        .param(QuestionAnswerAdvisor.FILTER_EXPRESSION, "planId == '" + plan.planId() + "'"))
                .tools(new PlanTools(plan))
                .call()
                .chatClientResponse();

        List<Document> docs = retrieved(response);
        String raw = response.chatResponse() == null ? null
                : response.chatResponse().getResult().getOutput().getText();
        String text = answerPolicy.apply(raw, !docs.isEmpty());

        List<Source> sources = docs.stream()
                .map(d -> new Source(String.valueOf(d.getMetadata().getOrDefault("source", "plan document")),
                        excerpt(d.getText()), d.getScore()))
                .toList();
        return new AskResponse(new Answer(text, sources, AnswerPolicy.DISCLAIMER, false, convId));
    }

    @SuppressWarnings("unchecked")
    private static List<Document> retrieved(ChatClientResponse response) {
        Object value = response.context().get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);
        return value instanceof List<?> list ? (List<Document>) list : List.of();
    }

    private static String excerpt(String text) {
        if (text == null) return "";
        return text.length() <= 240 ? text : text.substring(0, 240) + "...";
    }
}
