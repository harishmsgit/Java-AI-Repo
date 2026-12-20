# DRPP-Plan-Web

React 19 + TypeScript + Vite UI for TPA, FP and Associate users.

- Okta sign-in with Authorization Code + PKCE (`@okta/okta-auth-js`), no secret in the browser.
- Roles come from the access token's `groups` claim: `RP_TPA`, `RP_FP`, `RP_ASSOCIATE`.
- Talks only to DRPP-Plan-Domain-Service (the BFF) under `/bff/v1`.
- TanStack Query for server state, React Router for pages.

## Run locally
```bash
npm install
npm run dev          # http://localhost:5173, uses public/config.js (authMode 'local': pick a role, no Okta)
```
The BFF must be running on 8081 (Vite proxies `/bff`).

## Config
`public/config.js` is replaced at container start by `docker-entrypoint.sh` from env vars
`AUTH_MODE`, `OKTA_ISSUER`, `OKTA_SPA_CLIENT_ID`, `BFF_BASE_URL`. On EKS these come from the
`drpp-plan-web-config` secret (RPPM-External-Secrets, from AWS SSM). One image runs in every env.

## Deploy
`helm/drpp-plan-web` with `values-dev.yaml`, `values-stage.yaml`, `values-prod.yaml`. Pipeline: `.github/workflows/ci.yml`.
