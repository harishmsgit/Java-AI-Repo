package com.rpsp.plan.ai;

import java.io.IOException;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Structured output: turn an adoption agreement or plan summary into a typed Java record,
 * so an associate can pre-fill the "new plan" form instead of retyping it.
 */
@Service
public class PlanFeatureExtractor {

    private static final int MAX_CHARS = 20_000;

    public record PlanFeatures(String planName, String planType, Double employerMatchPct,
                               Double autoEnrollPct, String vestingSchedule, List<String> notableRules) {}

    private final ChatClient chatClient;
    private final Resource template;

    public PlanFeatureExtractor(@Qualifier("extractionChatClient") ChatClient chatClient,
                                @Value("classpath:prompts/extract-plan-features.st") Resource template) {
        this.chatClient = chatClient;
        this.template = template;
    }

    public PlanFeatures extract(MultipartFile file) throws IOException {
        String text = new TikaDocumentReader(new ByteArrayResource(file.getBytes())).get().stream()
                .map(Document::getText)
                .reduce("", (a, b) -> a + "\n" + b);
        if (text.length() > MAX_CHARS) {
            text = text.substring(0, MAX_CHARS);
        }
        String document = text;
        return chatClient.prompt()
                .user(u -> u.text(template).param("document", document))
                .call()
                .entity(PlanFeatures.class);
    }
}
