# Retirement Plan AI Platform (DRPP / RPSP / RPAM)

A small enterprise starter for employer retirement plan services, with a RAG "plan assistant" that
answers questions from a plan's own documents. Java 21 + Spring Boot 4.2 + Spring AI 2.1,
React 19, Python FastAPI, Postgres + pgvector, Okta + JWT, AWS EKS (dev, stage, prod).

**Every folder is a standalone project** (and its own private `java-ai-*` repository) with its own build, tests, Dockerfile, Helm chart and
CI/CD pipeline. Push each folder to its own Git repository. Only `local-dev/` ties them together on
a laptop.

## Services

| Project | Tech | Job |
|---|---|---|
| `drpp-plan-web` | React 19, TypeScript, Vite, TanStack Query, Okta Auth JS | UI for TPA, FP and Associate users |
| `drpp-plan-domain-service` | Java 21, Spring Boot 4.2 | BFF: validates the JWT, runs the ccm login gate, checks roles, maps to RPSP through `schemaMapping.json` |
| `ccm-user-management` | Java 21, Spring Boot 4.2, Postgres | Source of truth for users: status, role, TPA firm, employer access |
| `rpsp-plan-domain-service` | Java 21, Spring Boot 4.2, Spring AI 2.1 | Business logic, RAG assistant, persists to RPSP-SQL, sends plans to RPAM |
| `rpsp-sql` | Postgres 16 + pgvector, Flyway | RPSP data: plans, document vectors, chat memory |
| `rpam-plan-service` | Python 3.13, FastAPI, SQLAlchemy | Downstream plan account system |
| `rpam-sql` | Postgres 16, Flyway | RPAM data |
| `rppm-external-secrets` | AWS SSM, External Secrets Operator, Terraform | Config service: every client id, secret and password |
| `rpsp-infra` | Terraform | VPC, EKS, RDS, ECR, KMS, IAM (IRSA) per environment |
| `local-dev` | Docker Compose | Runs everything on a laptop |

## How a request flows

```
User (TPA / FP / Associate)
  |  Okta sign-in (Authorization Code + PKCE)  ->  access token (JWT, "groups" claim)
  v
DRPP-Plan-Web (React, nginx)
  |  Authorization: Bearer <JWT>
  v
DRPP-Plan-Domain-Service (BFF)
  |  1. validate JWT (issuer, audience api://retirement-plan)
  |  2. login gate: ccm-user-management says the user exists, is ACTIVE, and which employers they serve
  |  3. role check from schemaMapping.json "roles"
  |  4. map UI JSON -> RPSP JSON (schemaMapping.json)
  |  5. relay the same JWT                                 ccm-user-management (users, employers)
  v                                                              ^
RPSP-Plan-Domain-Service ------- employer access lookup ---------+
  |-------------------------------------------------> Amazon Bedrock (chat + embeddings, IAM role)
  |  @PreAuthorize, business rules, RAG assistant
  |----> RPSP-SQL (plans, vector_store, chat memory)
  |  Okta client-credentials JWT (scope rpam.write)
  v
RPAM-Plan-Service (FastAPI) ----> RPAM-SQL

RPPM-External-Secrets:  AWS SSM -> External Secrets Operator -> Kubernetes Secret -> pod env vars
RPSP-Infra:             Terraform for VPC, EKS, RDS x3 (rpsp, rpam, ccm), ECR, KMS, IAM
```

## Roles (from Okta groups)

| Okta group | Role | Can |
|---|---|---|
| `RP_TPA` | TPA | See and create plans for the employers assigned to them in ccm, ask the assistant |
| `RP_FP` | FP | See plans of their assigned employers and ask the assistant (read only) |
| `RP_ASSOCIATE` | ASSOCIATE | Everything, including uploading plan documents and AI extraction |

## The BFF to RPSP contract

`schemaMapping.json` lives in both Java services (`src/main/resources/contracts/`). RPSP is the
producer and owns it. It lists each model's field mapping (`bff` name, `rpsp` path, enum value
maps), and each operation's paths and allowed roles. The BFF uses it at runtime to map and to check
roles. RPSP's `ContractTest` fails the build if its DTOs or `@PreAuthorize` roles drift from it.

## AI stack used (all inside RPSP)

Embeddings, pgvector vector store, document reading and chunking, retrieval with metadata filter
(RAG), prompt templates, chat memory, tool calling, structured output, input and output guardrails,
token metrics, and an LLM-as-judge evaluation test. See `rpsp-plan-domain-service/README.md`.

## Users: ccm-user-management

Okta proves who someone is. ccm-user-management decides whether they may use the platform: the user
must exist there, be `ACTIVE`, have the same role as their Okta group, and (for TPA and FP) have at
least one employer assigned. The UI calls `GET /bff/v1/session` right after sign-in and shows a clear
message if the answer is no. See `OKTA_JWT_SETUP.md` for the full Okta setup.

## Postman

`postman/` has one collection for every service (31 requests, with tests) and environments for
local, dev, stage and prod. Each service repo also has its own `postman/` folder.

## Start here

Follow `EXECUTION_PLAN.md` from step 1. Step 1 runs everything locally with no Okta and no AWS.

Naming: the product and code use this startup's own names (DRPP, RPSP, RPAM, CCM). Sample employers are fictional.

## Assumptions to confirm

- Roles are TPA, FP and ASSOCIATE (you also wrote "FA" once; FP is used everywhere).
- ccm-user-management, not Okta, holds the TPA firm and employer access; Okta only adds `groups` and `email` claims.
- Amazon Bedrock is the AI provider on AWS (keeps data and credentials inside AWS). Ollama is used locally.
- GitHub Actions is the CI/CD tool. The pipelines are plain and easy to port.
- Example business rules (auto-enrollment 3% to 10% for new 401(k)/403(b) plans) need your compliance team's sign-off.
- One EKS cluster per environment. Hosts use `example.com` and AWS account `111122223333` as placeholders.
