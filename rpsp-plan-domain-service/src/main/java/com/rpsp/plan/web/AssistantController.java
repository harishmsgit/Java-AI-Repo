package com.rpsp.plan.web;

import java.io.IOException;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.rpsp.plan.ai.AskDto.AskRequest;
import com.rpsp.plan.ai.AskDto.AskResponse;
import com.rpsp.plan.ai.DocumentIngestionService;
import com.rpsp.plan.ai.DocumentIngestionService.IngestResult;
import com.rpsp.plan.ai.PlanAssistantService;
import com.rpsp.plan.ai.PlanFeatureExtractor;
import com.rpsp.plan.ai.PlanFeatureExtractor.PlanFeatures;
import com.rpsp.plan.security.UserDirectory;

@RestController
@RequestMapping("/api/v1")
public class AssistantController {

    private final PlanAssistantService assistant;
    private final DocumentIngestionService ingestion;
    private final PlanFeatureExtractor extractor;
    private final UserDirectory users;

    public AssistantController(PlanAssistantService assistant, DocumentIngestionService ingestion,
                               PlanFeatureExtractor extractor, UserDirectory users) {
        this.assistant = assistant;
        this.ingestion = ingestion;
        this.extractor = extractor;
        this.users = users;
    }

    @PostMapping("/plans/{id}/ask")
    @PreAuthorize("hasAnyRole('TPA','FP','ASSOCIATE')")
    public AskResponse ask(@PathVariable String id, @Valid @RequestBody AskRequest request) {
        return assistant.ask(id, request.query().text(), request.query().conversationId(), users.current());
    }

    @PostMapping(path = "/plans/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ASSOCIATE')")
    public IngestResult upload(@PathVariable String id, @RequestParam("file") MultipartFile file) throws IOException {
        return ingestion.ingest(id, file, users.current());
    }

    @PostMapping(path = "/ai/extract-plan-features", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ASSOCIATE')")
    public PlanFeatures extract(@RequestParam("file") MultipartFile file) throws IOException {
        users.current(); // the caller must be an active user in ccm-user-management
        return extractor.extract(file);
    }
}
