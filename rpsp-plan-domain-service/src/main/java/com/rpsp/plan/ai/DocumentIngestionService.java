package com.rpsp.plan.ai;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.rpsp.plan.plan.Plan;
import com.rpsp.plan.plan.PlanService;
import com.rpsp.plan.security.CurrentUser;

/**
 * Ingestion pipeline (the "R" in RAG starts here):
 * read (PDF, Word, text via Tika) -> split into chunks -> embed -> store in pgvector with metadata.
 */
@Service
public class DocumentIngestionService {

    private final VectorStore vectorStore;
    private final PlanService planService;
    private final TokenTextSplitter splitter = TokenTextSplitter.builder()
            .withChunkSize(500)      // tokens per chunk
            .withChunkOverlap(50)    // small overlap so a rule split across chunks is still found
            .build();

    public DocumentIngestionService(VectorStore vectorStore, PlanService planService) {
        this.vectorStore = vectorStore;
        this.planService = planService;
    }

    public record IngestResult(String planId, String document, int chunks) {}

    public IngestResult ingest(String planId, MultipartFile file, CurrentUser user) throws IOException {
        Plan plan = planService.load(planId, user);
        String name = safeName(file.getOriginalFilename());

        List<Document> pages = new TikaDocumentReader(new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return name;
            }
        }).get();

        List<Document> chunks = splitter.apply(pages).stream()
                .map(c -> new Document(c.getText(), Map.of(
                        "planId", plan.getPlanId(),
                        "source", name,
                        "uploadedBy", user.userId())))
                .toList();

        // Re-uploading the same file replaces its old chunks.
        vectorStore.delete("planId == '" + plan.getPlanId() + "' && source == '" + name + "'");
        vectorStore.add(chunks);
        return new IngestResult(plan.getPlanId(), name, chunks.size());
    }

    /** Only letters, digits, dot, dash, underscore: keeps the filter expression safe. */
    static String safeName(String original) {
        String n = original == null || original.isBlank() ? "document" : original;
        n = n.replaceAll("[^A-Za-z0-9._-]", "_");
        return n.length() > 100 ? n.substring(0, 100) : n;
    }
}
