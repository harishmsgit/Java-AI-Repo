# ccm-user-management

Java 21, Spring Boot 4.2, Postgres. **The source of truth for platform users.** Okta proves who
someone is; this service decides whether they may use the platform and what they may touch.

## What it keeps
| Table | What |
|---|---|
| `app_user` | email, name, role (TPA, FP, ASSOCIATE), status, TPA firm, Okta subject (linked on first sign-in), last login |
| `employer` | employers (plan sponsors) on the platform |
| `user_employer_access` | which employers a TPA or FP may work with (associates see all) |

User status: `PENDING_ACTIVATION` (invited, onboarding not finished), `ACTIVE`, `SUSPENDED`, `DISABLED`.

## The login gate
1. User signs in with Okta in DRPP-Plan-Web.
2. The UI calls the BFF `GET /bff/v1/session`; the BFF calls `POST /api/v1/users/me/login-check` here with the same token.
3. This service finds the user by Okta subject, or on first sign-in by the token's `email` claim, and answers:
   - `allowed: true` with the profile and employers, or
   - `allowed: false` with a reason: `USER_NOT_FOUND`, `USER_PENDING_ACTIVATION`, `USER_SUSPENDED`,
     `USER_DISABLED`, `ROLE_MISMATCH` (Okta group differs from the role here), `NO_EMPLOYER_ACCESS`.
4. After that, the BFF and RPSP call `GET /api/v1/users/me/access` (read only, cached 60 seconds) on each request.
   RPSP uses the employer list for row-level access: a TPA or FP only sees and creates plans for their employers.

## API
| Method and path | Who |
|---|---|
| POST `/api/v1/users/me/login-check`, GET `/api/v1/users/me/access` | any signed-in user |
| GET/POST `/api/v1/users`, GET `/api/v1/users/{id}` | ASSOCIATE |
| PATCH `/api/v1/users/{id}/status`, PUT `/api/v1/users/{id}/employers` | ASSOCIATE |
| GET/POST `/api/v1/employers` | ASSOCIATE |

## Database
Flyway runs at start-up from `src/main/resources/db/migration` (this service owns a small schema, so it
migrates itself; the plan databases use separate -sql projects). The `local` profile also loads
`db/seed-local` with fictional users: `associate@local.test`, `tpa@local.test`, `fp@local.test`, `pending@local.test`.

## Run locally
```bash
cd ../local-dev && docker compose up -d ccm-db
cd ../ccm-user-management
mvn spring-boot:run -Dspring-boot.run.profiles=local      # port 8084; headers X-Dev-Role and X-Dev-User
mvn test
```
Env vars on EKS (secret `ccm-user-management-secrets`): `CCM_DB_URL`, `CCM_DB_USERNAME`, `CCM_DB_PASSWORD`, `OKTA_ISSUER`, `OKTA_AUDIENCE`.
Postman: `postman/`.
