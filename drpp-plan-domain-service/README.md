# DRPP-Plan-Domain-Service (BFF)

Java 21, Spring Boot 4.2. Backend-for-frontend for DRPP-Plan-Web. It holds **no business logic**.

For every call it:
1. Validates the Okta JWT (issuer + audience `api://retirement-plan`) and maps `groups` to roles.
2. Asks ccm-user-management whether the user may use the platform (`UserAccessGate`, cached 60 seconds).
   `GET /bff/v1/session` is the full login check the UI calls right after sign-in.
3. Checks the role against the operation's `roles` in `contracts/schemaMapping.json`.
4. Maps the UI body to the RPSP contract (`SchemaMapping.toRpsp`), calls RPSP-Plan-Domain-Service.
5. Relays the user's own token to RPSP (token relay), so RPSP checks the same user again.
6. Maps the answer back for the UI (`SchemaMapping.toBff`).

## The contract
`src/main/resources/contracts/schemaMapping.json` is a copy of the file owned by
rpsp-plan-domain-service (the producer). To change the contract: bump `contractVersion`,
change it in RPSP first (its `ContractTest` must pass), then copy it here (`SchemaMappingTest` must pass).

## Run locally (no Okta)
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local     # port 8081; send X-Dev-Role: TPA | FP | ASSOCIATE
mvn test
```

| Endpoint | Roles |
|---|---|
| GET `/bff/v1/session` | any signed-in user (ccm decides) |
| GET `/bff/v1/plans`, GET `/bff/v1/plans/{id}` | TPA, FP, ASSOCIATE |
| POST `/bff/v1/plans` | TPA (own employers only), ASSOCIATE |
| POST `/bff/v1/plans/{id}/ask` | TPA, FP, ASSOCIATE |
| POST `/bff/v1/plans/{id}/documents`, POST `/bff/v1/ai/extract-plan-features` | ASSOCIATE |

Env vars (from the `drpp-plan-domain-service-secrets` secret on EKS): `OKTA_ISSUER`, `OKTA_AUDIENCE`, plus `RPSP_BASE_URL`, `CCM_BASE_URL`, `WEB_ORIGIN`.
Postman: `postman/`.
