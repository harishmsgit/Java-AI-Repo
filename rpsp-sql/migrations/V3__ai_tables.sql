-- Vector store used by Spring AI PgVectorStore (matches its default table layout).
-- 1024 dimensions = Amazon Titan Text Embeddings v2 (AWS) and mxbai-embed-large (local Ollama).
-- If you change the embedding model's dimensions, add a new migration and re-ingest documents.
CREATE TABLE vector_store (
    id        UUID DEFAULT uuid_generate_v4() PRIMARY KEY,
    content   TEXT,
    metadata  JSON,
    embedding VECTOR(1024)
);
CREATE INDEX spring_ai_vector_index ON vector_store USING HNSW (embedding vector_cosine_ops);
-- Every query filters by plan, so index that metadata key too.
CREATE INDEX vector_store_plan_idx ON vector_store ((metadata ->> 'planId'));

-- Chat memory used by Spring AI JdbcChatMemoryRepository (copied from spring-ai 2.1.1 schema-postgresql.sql).
CREATE TABLE IF NOT EXISTS SPRING_AI_CHAT_MEMORY (
    conversation_id VARCHAR(36) NOT NULL,
    content         TEXT        NOT NULL,
    type            VARCHAR(10) NOT NULL CHECK (type IN ('USER', 'ASSISTANT', 'SYSTEM', 'TOOL')),
    "timestamp"     TIMESTAMP   NOT NULL,
    sequence_id     BIGINT      NOT NULL
);
CREATE INDEX IF NOT EXISTS SPRING_AI_CHAT_MEMORY_CONVERSATION_ID_TIMESTAMP_IDX
    ON SPRING_AI_CHAT_MEMORY (conversation_id, "timestamp");
CREATE INDEX IF NOT EXISTS SPRING_AI_CHAT_MEMORY_CONVERSATION_ID_SEQUENCE_ID_IDX
    ON SPRING_AI_CHAT_MEMORY (conversation_id, sequence_id);
