package com.rpsp.plan.ai;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** RPSP side of the AskRequest / AskResponse models in schemaMapping.json. */
public final class AskDto {

    private AskDto() {
    }

    public record AskRequest(@NotNull @Valid Query query) {}

    public record Query(@NotNull String text, @Size(max = 36) String conversationId) {}

    public record AskResponse(Answer answer) {}

    public record Answer(String text, List<Source> sources, String disclaimer, boolean blocked,
                         String conversationId) {}

    public record Source(String document, String excerpt, Double score) {}
}
