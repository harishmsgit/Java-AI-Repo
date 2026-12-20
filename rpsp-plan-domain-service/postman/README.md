# Postman

Import `java-ai-rpsp-plan-domain-service.postman_collection.json` and the four `retirement-plan-<env>.postman_environment.json` files.

- **local**: no Okta. `dev_role` / `dev_user` pick a seeded ccm user.
- **dev / stage / prod**: Authorization tab > Get New Access Token (Okta, Authorization Code + PKCE).
  Internal services are reached with `kubectl port-forward` (ports 18082 RPSP, 18083 RPAM, 18084 ccm), for example
  `kubectl -n retirement-plan-dev port-forward svc/ccm-user-management 18084:8084`.
- Client secrets are placeholders. Paste real values into your local Postman environment only (marked secret), never commit them.
