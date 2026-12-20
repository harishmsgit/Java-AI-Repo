# Execution plan: from laptop to EKS prod

Work through the steps in order. Each step ends with a **Done when** check, so you always know
whether you can move on. Values in `CAPS` or marked `REPLACE_ME` are yours to fill in.

---

## Step 0. Get the tools and accounts ready

1. Install: JDK 21, Maven 3.9, Node 22, Python 3.13, Docker Desktop, AWS CLI v2, Terraform 1.9+,
   kubectl, Helm 3, psql.
2. The repositories already exist as private `java-ai-*` repos under your GitHub account (one per service,
   including `java-ai-ccm-user-management`). Clone them side by side into folders named without the `java-ai-` prefix.
3. Get `local-dev/` and `postman/` from Java-AI-Repo.
4. Accounts you will need later: an AWS account, an Okta Integrator (developer) org, and GitHub.

**Done when** every repository has its code and `mvn test` / `npm run build` / `pytest` pass on your machine.

---

## Step 1. Run everything locally (no Okta, no AWS)

```bash
cd local-dev
docker compose up -d rpsp-db rpam-db ccm-db rpsp-migrate rpam-migrate ollama
docker compose exec ollama ollama pull llama3.2
docker compose exec ollama ollama pull mxbai-embed-large
```
Then start the apps from your IDE or terminal, each in its own folder:
```bash
# ccm-user-management (loads fictional users: associate@, tpa@, fp@, pending@local.test)
mvn spring-boot:run -Dspring-boot.run.profiles=local
# rpam-plan-service
DATABASE_URL=postgresql+psycopg://rpam_app:local-only-password@localhost:5433/rpam AUTH_DISABLED=true uvicorn app.main:app --port 8083
# rpsp-plan-domain-service
mvn spring-boot:run -Dspring-boot.run.profiles=local
# drpp-plan-domain-service
mvn spring-boot:run -Dspring-boot.run.profiles=local
# drpp-plan-web
npm run dev
```
Or build and run all of it in containers: `docker compose up -d --build`.

Try it at http://localhost:5173:
1. Sign in as **Asha (Associate)**, create a plan for Acme Manufacturing (401(k), match 4%, auto-enroll 3%, 3-year cliff).
2. Open the plan and upload a sample plan document (a PDF or Word summary plan description).
3. Ask: "When does the employer match vest?" and "What is the auto-enrollment rate?"
4. Switch to **Fiona (FP)**: you only see Initech's plans and the "New plan" form is gone.
   Switch to **Pat (TPA, pending)**: the portal explains the account is still being set up (ccm login gate).
5. Check the downstream copy: `curl localhost:8083/api/v1/plan-accounts/<plan id>`.

**Done when** the plan shows in RPAM, and the assistant answers with sources from your document.

---

## Step 2. Understand and tune the AI part (your first AI project)

Read the code in this order; each file is short:
1. `DocumentIngestionService`: read the file, split into 500-token chunks, embed, store in `vector_store` with `planId`.
2. `AiConfig`: the advisors chain (SafeGuard, memory, RAG retrieval) around the chat model.
3. `PlanAssistantService`: input guard, call, collect sources, output policy.
4. `prompts/plan-assistant-system.st` and `prompts/rag-context.st`: the prompts.
5. `PlanTools` (tool calling) and `PlanFeatureExtractor` (structured output).

Things to try:
- Change `app.ai.rag.top-k` (4) and `similarity-threshold` (0.5); see how answers change.
- Ask something not in the document: the answer should say it could not find it.
- Ask with a fake SSN: the guardrail blocks it before any model call.
- Look at `http://localhost:8082/actuator/prometheus` for `gen_ai_client_token_usage` (cost tracking).
- Run the evaluation test: `RUN_AI_EVAL=true mvn -Dtest=RagEvaluationIT test`.

**Done when** you can explain each step of the RAG flow and you have 5 to 10 real questions with expected answers written down (they become evaluation tests).

---

## Step 3. Set up Okta (identity and JWT)

The full click-by-click guide, checked against current Okta docs, is `OKTA_JWT_SETUP.md`. In short:
1. **Security > API > Authorization Servers > Add**: name `retirement-plan`, audience `api://retirement-plan`.
   Note the issuer URL, for example `https://YOUR_OKTA_DOMAIN/oauth2/aus...`.
2. **Scopes**: add `plans.read`, `plans.write`, `plans.ask`, `rpam.write`.
3. **Directory > Groups**: create `RP_TPA`, `RP_FP`, `RP_ASSOCIATE` and add test users.
4. **Claims** on the authorization server:
   - `groups` in the access token, value type Groups, filter "starts with" `RP_`.
   - `email` in the access token, value type Expression, `user.email` (ccm links the Okta account by email on first sign-in).
5. **Applications > Create App Integration > OIDC > Single-Page Application** for DRPP-Plan-Web:
   grant type Authorization Code (PKCE), sign-in redirect `http://localhost:5173/login/callback`
   plus each env's `https://plans-<env>.example.com/login/callback`, sign-out redirect the site root.
   Note the client id (not secret: SPAs have none).
6. **Applications > Create App Integration > API Services** for RPSP to RPAM (client credentials).
   Note the client id and client secret. Do not paste them anywhere except AWS SSM (Step 6).
7. **Access Policies** on the authorization server: one rule allowing the SPA (Authorization Code)
   with the plans scopes, one rule allowing the service app (Client Credentials) with `rpam.write` only.
8. Test locally with real tokens: run the Java services **without** the `local` profile, set
   `OKTA_ISSUER` and `OKTA_AUDIENCE` env vars, and set `authMode: 'okta'` plus the issuer and SPA
   client id in `drpp-plan-web/public/config.js`.

9. Add each Okta test user to ccm-user-management with the same email and role (Postman: "Create user",
   "Set employer access", "Activate user").

**Done when** a test user in `RP_FP` signs in, `GET /bff/v1/session` says `allowed: true`, they see their employers' plans,
and they get 403 when calling POST `/bff/v1/plans`.

---

## Step 4. Build the AWS foundation for dev (`rpsp-infra`)

1. Create the Terraform state bucket once: `retirement-plan-tfstate-<ACCOUNT_ID>` (versioning on, public access blocked).
2. In the Bedrock console (your region), request access to a chat model and to **Titan Text Embeddings V2**.
   Put the chat model's id in `/retirement-plan/<env>/rpsp-plan-domain-service/bedrock-chat-model-id` in Step 6.
3. Apply:
   ```bash
   cd rpsp-infra/terraform
   terraform init -backend-config=env/backend-dev.hcl
   terraform plan -var-file=env/dev.tfvars
   terraform apply -var-file=env/dev.tfvars
   ```
4. Create the IAM role for the AWS Load Balancer Controller (AWS guide "Install the AWS Load Balancer Controller"),
   then install the cluster add-ons: `../bootstrap/install-cluster-addons.sh dev`.
5. Request an ACM certificate for `*.example.com` (your domain) and put its ARN in the web and BFF `values-dev.yaml`.

**Done when** `kubectl get nodes` shows ready nodes and both RDS instances are available.

---

## Step 5. Prepare the databases

1. Get each RDS master password from Secrets Manager (`terraform output rpsp_db_master_secret_arn`).
2. From inside the VPC (for example `kubectl run psql --rm -it --image=postgres:16 -- bash`), create the app users:
   ```sql
   -- on the rpsp instance
   CREATE USER rpsp_app WITH PASSWORD 'GENERATE_A_STRONG_ONE';
   -- on the rpam instance
   CREATE USER rpam_app WITH PASSWORD 'GENERATE_A_STRONG_ONE';
   ```
   ccm-user-management migrates its own schema at start-up, so it connects as `ccm_owner` (the RDS master user of the ccm instance).
3. Keep these passwords only long enough to put them in SSM in Step 6.

**Done when** both app users exist.

---

## Step 6. Put every secret in AWS (`rppm-external-secrets`)

1. Create the parameters (placeholder values):
   ```bash
   cd rppm-external-secrets/terraform
   terraform init -backend-config=env/backend-dev.hcl
   terraform apply -var-file=env/dev.tfvars
   ```
2. Set the real values, one by one (`../scripts/put-parameter.sh dev <key>`):

   | Key | Value |
   |---|---|
   | `okta/issuer` | Okta issuer URL from Step 3 |
   | `okta/audience` | `api://retirement-plan` |
   | `okta/spa-client-id` | SPA client id |
   | `rpsp-plan-domain-service/rpam-client-id` | service app client id |
   | `rpsp-plan-domain-service/rpam-client-secret` | service app client secret |
   | `rpsp-plan-domain-service/db-url` | `jdbc:postgresql://<rpsp endpoint>:5432/rpsp?sslmode=require` |
   | `rpsp-plan-domain-service/db-username` / `db-password` | `rpsp_app` / its password |
   | `rpsp-plan-domain-service/bedrock-chat-model-id` | chat model id enabled in Step 4 |
   | `ccm-user-management/db-url` / `db-username` / `db-password` | `jdbc:postgresql://<ccm endpoint>:5432/ccm?sslmode=require` / `ccm_owner` / its password |
   | `rpam-plan-service/database-url` | `postgresql+psycopg://rpam_app:<pw>@<rpam endpoint>:5432/rpam?sslmode=require` |
   | `rpsp-sql/flyway-url`, `flyway-user`, `flyway-password`, `app-user` | rpsp JDBC URL, `rpsp_owner`, master password, `rpsp_app` |
   | `rpam-sql/flyway-url`, `flyway-user`, `flyway-password`, `app-user` | rpam JDBC URL, `rpam_owner`, master password, `rpam_app` |

3. Sync them into the cluster: `kubectl apply -f ../k8s/dev/`

**Done when** `kubectl get externalsecrets -n retirement-plan-dev` shows every secret as `SecretSynced`.

---

## Step 7. Set up CI/CD

1. In AWS, create an IAM role that GitHub can assume through OIDC (trust `token.actions.githubusercontent.com`
   for your repositories), allowed to push to ECR and `eks:DescribeCluster`. Map it in EKS access entries
   with permission to deploy into the `retirement-plan-*` namespaces.
2. In each GitHub repository, set variables `AWS_DEPLOY_ROLE_ARN` and `AWS_REGION`.
3. Create GitHub environments `dev`, `stage`, `prod`. Add required reviewers on `stage` and `prod`.

**Done when** a push to `main` on any service runs its tests and pushes its image to ECR.

---

## Step 8. Deploy to dev

Deploy in this order the first time (the pipelines do it for you afterwards):
1. `rpsp-sql` and `rpam-sql` (migration Jobs)
2. `ccm-user-management`, then add your first associate user (Postman "Create user", "Activate user")
3. `rpam-plan-service`
4. `rpsp-plan-domain-service`
5. `drpp-plan-domain-service`
6. `drpp-plan-web`

Manual equivalent for one service:
```bash
helm upgrade --install rpsp-plan-domain-service helm/rpsp-plan-domain-service \
  -n retirement-plan-dev -f helm/rpsp-plan-domain-service/values-dev.yaml --set image.tag=<git sha> --wait
```
Smoke test in dev: sign in as each role, create a plan, upload a document, ask a question,
check RPAM got the plan, and check `/actuator/health` on each service.

Postman: import `postman/` from Java-AI-Repo, choose the `retirement-plan-dev` environment.

**Done when** all six deployments are healthy and the smoke test passes for all three roles.

---

## Step 9. Stage

1. Repeat Steps 4 to 6 with `env/stage.tfvars`, `backend-stage.hcl`, `k8s/stage/`.
2. Add the stage redirect URIs in the Okta SPA app.
3. Promote: approve `deploy-stage` in each pipeline (same image as dev, no rebuild).
4. Run your evaluation questions against stage, and a simple load test on the ask endpoint
   (watch Bedrock latency and token metrics).

**Done when** evaluation passes and the load test meets your target response time.

---

## Step 10. Prod

1. Repeat Steps 4 to 6 with prod values (multi-AZ RDS, deletion protection and 14-day backups are already on in `prod.tfvars`).
2. Before go-live:
   - Restrict the EKS API endpoint to your network (`cluster_endpoint_public_access_cidrs`).
   - Add AWS WAF on the ALB, CloudWatch alarms (5xx rate, latency, RDS CPU and storage, Bedrock throttling).
   - Turn on CloudWatch Container Insights or Prometheus + Grafana for the `/actuator/prometheus` metrics.
   - Set a Bedrock cost budget alarm.
   - Review the example business rules and prompt wording with compliance.
3. Approve `deploy-prod` in each pipeline.

**Done when** prod smoke tests pass and alarms are firing to your on-call channel in a test.

---

## Step 11. Next: Drools rule engine

1. Add `org.drools:drools-engine` to rpsp-plan-domain-service.
2. Create `DroolsPlanRulesEngine implements PlanRulesEngine`; move the example rules into `.drl` files
   (business rules, then dealer rules for TPA / FP / Associate).
3. Switch beans with a property (`rules.engine=simple|drools`). Nothing else changes, because
   `PlanService` only knows the interface.
4. Keep `SimplePlanRulesEngineTest` cases as the first Drools tests.

---

## What runs where

| Env | Cluster | Namespace | Hosts |
|---|---|---|---|
| dev | `retirement-plan-dev` | `retirement-plan-dev` | `plans-dev.example.com`, `plans-api-dev.example.com` |
| stage | `retirement-plan-stage` | `retirement-plan-stage` | `plans-stage.example.com`, `plans-api-stage.example.com` |
| prod | `retirement-plan-prod` | `retirement-plan-prod` | `plans.example.com`, `plans-api.example.com` |

RPSP and RPAM have no public ingress; only the web app and the BFF are reachable from the internet.
