# local-dev

Runs all services on a laptop with Docker Compose. Not deployed anywhere.
Each service is still its own project; this folder only wires them together.

- Infra only (run the apps from your IDE): `docker compose up -d rpsp-db rpam-db rpsp-migrate rpam-migrate ollama`
- Everything in containers: `docker compose up -d --build`, then open http://localhost:8080
- Pull the local AI models once: `docker compose exec ollama ollama pull llama3.2` and `... pull mxbai-embed-large`
- Reset all data: `docker compose down -v`

Passwords in this folder are local throwaways. Real secrets only live in AWS SSM (see rppm-external-secrets).
