# RPSP-Plan-Domain-Service

Java 21, Spring Boot 4.2, Spring AI 2.1. All plan business logic, the RAG plan assistant,
persistence in RPSP-SQL (Postgres + pgvector), and publishing plans to RPAM-Plan-Service.

## AI stack, and where each piece lives
| Piece | Where |
|---|---|
| Chat model (Bedrock on AWS, Ollama locally) | `spring.ai.model.chat` in `application.yml` |
| Embedding model (Titan Text v2 / mxbai-embed-large, both 1024 dims) | `spring.ai.model.embedding` |
| Document reading (PDF, Word, text) | `DocumentIngestionService` (Tika reader) |
| Chunking | `TokenTextSplitter` 500 tokens, 50 overlap |
| Vector store | pgvector table `vector_store` (created by rpsp-sql) |
| Retrieval + prompt augmentation (RAG) | `QuestionAnswerAdvisor`, filtered by `planId` |
| Prompt templates | `src/main/resources/prompts/*.st` |
| Conversation memory | `MessageChatMemoryAdvisor` + JDBC table `SPRING_AI_CHAT_MEMORY` |
| Tool calling | `PlanTools` (`@Tool`), bound to one plan per request |
| Structured output | `PlanFeatureExtractor` (`.entity(PlanFeatures.class)`) |
| Guardrails | `PromptGuard` (input), `SafeGuardAdvisor` (topics), `AnswerPolicy` (output, no-source refusal, masking) |
| Observability | Micrometer metrics at `/actuator/prometheus` (token usage, latency) |
| Evaluation | `RagEvaluationIT` (RelevancyEvaluator), run with `RUN_AI_EVAL=true` |

## Business rules
`rules/PlanRulesEngine` with `SimplePlanRulesEngine` (example rules). The Drools rule engine
(business rules, dealer rules for TPA / FP / Associate) will implement the same interface later.

## Run locally
```bash
cd ../local-dev && docker compose up -d rpsp-db rpam-db rpsp-migrate rpam-migrate ollama
docker compose exec ollama ollama pull llama3.2 && docker compose exec ollama ollama pull mxbai-embed-large
cd ../rpsp-plan-domain-service
mvn spring-boot:run -Dspring-boot.run.profiles=local    # port 8082, X-Dev-Role header, no Okta, no AWS
mvn test                                                # unit + contract tests
```

## Security
- Resource server: validates the user's Okta token relayed by the BFF; `@PreAuthorize` per endpoint.
- Row-level access from ccm-user-management (`UserDirectory`, cached 60 seconds): a TPA or FP only sees and
  creates plans for the employers assigned to them; associates see all.
- RPSP to RPAM uses Okta client credentials (`rpam` registration, scope `rpam.write`).
- Bedrock access is through the pod's IAM role (IRSA). No AWS keys.
