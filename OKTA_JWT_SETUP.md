# Okta and JWT setup guide

How sign-in and tokens work across the platform, and exactly what to click in Okta.
Checked against Okta's developer docs in December 2026 (links at the end).

## 1. The model in one picture

```
Browser --(1) Okta sign-in, Authorization Code + PKCE--> Okta
Browser <--(2) access token (JWT): sub, email, groups, scp, aud=api://retirement-plan
Browser --(3) GET /bff/v1/session, Bearer JWT--> BFF --(4) relay JWT--> ccm-user-management
                                                      <-- allowed? role, employers
Browser --(5) plan calls, Bearer JWT--> BFF --(6) relay JWT--> RPSP --(7) relay JWT--> ccm (who is this?)
                                                                RPSP --(8) client-credentials JWT, scp=rpam.write--> RPAM
```

- **Okta authenticates**: it proves who the person is and puts their groups in the token.
- **ccm-user-management authorizes**: it is the source of truth for whether the person may use the
  platform (status), their role, their TPA firm and which employers they may work with.
- Every service validates the JWT itself (signature, issuer, audience, expiry). Nobody trusts a header.
- Service to service without a user (RPSP to RPAM) uses the client-credentials flow with its own scope.

## 2. Create the Okta org

1. Sign up at developer.okta.com (the free org type is now the **Okta Integrator Free Plan**).
2. Limits to know: 10 active users, and the org is deactivated if nobody signs in for 90 days in a row.
   Use it for dev and stage; use a paid Okta org (with API Access Management) for prod.

## 3. Authorization server

The free org has a custom authorization server called `default`. You can use it, or create your own:

1. **Security > API > Authorization Servers > Add Authorization Server**
2. Name `retirement-plan`, Audience `api://retirement-plan`.
3. Note the **Issuer URI** (for example `https://YOUR_OKTA_DOMAIN/oauth2/aus...`). This is `OKTA_ISSUER`.
   The audience is `OKTA_AUDIENCE`.

### Scopes (Scopes tab > Add Scope)

| Scope | Used by |
|---|---|
| `plans.read` | the web app (users) |
| `plans.write` | the web app (users) |
| `plans.ask` | the web app (users) |
| `rpam.write` | RPSP calling RPAM (no user) |

### Claims (Claims tab > Add Claim)

| Name | Include in | Value type | Value / filter | Why |
|---|---|---|---|---|
| `groups` | Access Token | Groups | Filter: Starts with `RP_` | roles for BFF, RPSP, ccm |
| `email` | Access Token | Expression | `user.email` | ccm links the Okta account to the invited user on first sign-in |

Okta's guide uses "Matches regex `.*`" for groups; "Starts with `RP_`" keeps unrelated groups out of the token.
After creating, decode a token and check the claim names (Okta's own example shows a different key name than entered).

## 4. Groups and users

1. **Directory > Groups > Add Group**: `RP_TPA`, `RP_FP`, `RP_ASSOCIATE`.
2. **Directory > People**: add test users and put each in one group.
3. Create the same people in ccm-user-management (`POST /api/v1/users` as an associate) with the
   **same email** and the matching role, set them `ACTIVE`, and assign their employers.
   If Okta and ccm disagree on the role, ccm refuses the sign-in with `ROLE_MISMATCH`.

## 5. App: DRPP-Plan-Web (single-page app)

1. **Applications > Applications > Create App Integration**
2. Sign-in method **OIDC - OpenID Connect**, application type **Single-Page Application**. (No client secret: SPAs can't keep one.)
3. Grant types: **Authorization Code** (uses PKCE) and **Refresh Token** (rotation is on by default).
4. Sign-in redirect URIs: `http://localhost:5173/login/callback`, `https://plans-dev.example.com/login/callback`,
   `https://plans-stage.example.com/login/callback`, `https://plans.example.com/login/callback`.
5. Sign-out redirect URIs: the matching site roots.
6. Assignments: limit to the groups `RP_TPA`, `RP_FP`, `RP_ASSOCIATE`.
7. Note the **Client ID**. It goes in SSM as `/retirement-plan/<env>/okta/spa-client-id`.
8. **Security > API > Trusted Origins**: add `http://localhost:5173` and each env's site root (needed for sign-out and CORS).

## 6. App: RPSP to RPAM (machine to machine)

1. **Create App Integration > API Services**, name `rpsp-to-rpam`.
2. Note the **Client ID** and **Client secret**. Put them only in SSM:
   `/retirement-plan/<env>/rpsp-plan-domain-service/rpam-client-id` and `.../rpam-client-secret`
   (SecureString, set with `rppm-external-secrets/scripts/put-parameter.sh`). Never in Git, Helm values or images.
3. Later, for prod, consider switching the client authentication to a private key JWT instead of a shared secret.

## 7. Access policies (authorization server > Access Policies)

| Policy | Assigned to | Rule |
|---|---|---|
| `Plan portal users` | the SPA | Grant: Authorization Code, Refresh Token. User: member of `RP_TPA`, `RP_FP` or `RP_ASSOCIATE`. Scopes: `openid profile email offline_access plans.read plans.write plans.ask`. Access token lifetime: 15 to 60 minutes. |
| `Service to service` | `rpsp-to-rpam` | Grant: Client Credentials. Scopes: `rpam.write` only. Access token lifetime: 60 minutes. |

Rules are allowlists: a request that matches no rule fails, so a user outside the three groups cannot get a token.

## 8. How each service checks the JWT

| Service | Checks | Code |
|---|---|---|
| drpp-plan-domain-service (BFF) | signature (JWKS), issuer, audience, expiry; `groups` to roles; ccm login gate (cached 60 s); operation roles from `schemaMapping.json` | `SecurityConfig`, `UserAccessGate`, `PlanBffController` |
| ccm-user-management | same JWT checks; user exists, status `ACTIVE`, Okta group equals recorded role, has employers | `SecurityConfig`, `UserAccessService` |
| rpsp-plan-domain-service | same JWT checks; `@PreAuthorize` per endpoint; ccm lookup for employer access (row-level) | `SecurityConfig`, `UserDirectory`, `PlanService` |
| rpam-plan-service (FastAPI) | PyJWT with Okta JWKS (`{issuer}/v1/keys`), RS256, issuer, audience, `scp` contains `rpam.write` | `app/security.py` |

Spring settings (all three Java services):
```yaml
spring.security.oauth2.resourceserver.jwt.issuer-uri: ${OKTA_ISSUER}
spring.security.oauth2.resourceserver.jwt.audiences: ${OKTA_AUDIENCE}
```
RPSP's client-credentials client:
```yaml
spring.security.oauth2.client.registration.rpam:
  client-id: ${RPSP_TO_RPAM_CLIENT_ID}
  client-secret: ${RPSP_TO_RPAM_CLIENT_SECRET}
  authorization-grant-type: client_credentials
  scope: rpam.write
spring.security.oauth2.client.provider.okta.token-uri: ${OKTA_ISSUER}/v1/token
```

## 9. Where every value lives

| Value | Secret? | SSM parameter |
|---|---|---|
| Issuer URI | no | `/retirement-plan/<env>/okta/issuer` |
| Audience | no | `/retirement-plan/<env>/okta/audience` |
| SPA client id | no (public by design) | `/retirement-plan/<env>/okta/spa-client-id` |
| rpsp-to-rpam client id | yes | `/retirement-plan/<env>/rpsp-plan-domain-service/rpam-client-id` |
| rpsp-to-rpam client secret | yes | `/retirement-plan/<env>/rpsp-plan-domain-service/rpam-client-secret` |

External Secrets Operator copies them into each service's Kubernetes secret; pods read them as env vars.

## 10. Test it

1. Local first with the `local` profile (no Okta), to see the flow with the seeded ccm users.
2. Then with Okta: in Postman use the collection's OAuth 2.0 settings (Authorization Code with PKCE,
   callback `https://oauth.pstmn.io/v1/callback`, add it to the SPA's sign-in redirect URIs for dev only),
   or sign in through the web app.
3. Decode the access token and confirm `aud`, `iss`, `groups`, `email`, `scp`.
4. Call `GET /bff/v1/session`: an active user gets `allowed: true` with their employers; an unknown
   user gets `USER_NOT_FOUND`; a pending user gets `USER_PENDING_ACTIVATION`.
5. Service token: run Postman's "Okta: service token (client credentials)" request and call RPAM with it.

## Sources
- Okta Developer Edition changes and the Integrator Free Plan: https://developer.okta.com/blog/2025/05/13/okta-developer-edition-changes
- Org defaults and limits: https://developer.okta.com/docs/reference/org-defaults/
- Add a groups claim (custom authorization server): https://developer.okta.com/docs/guides/customize-tokens-groups-claim/add-groups-claim-custom-as/
- Create access policies: https://developer.okta.com/docs/guides/customize-authz-server/create-access-policies
- Sign in to a SPA (redirect): https://developer.okta.com/docs/guides/sign-into-spa-redirect/main/
- Client credentials flow: https://developer.okta.com/docs/guides/implement-grant-type/clientcreds/main/
