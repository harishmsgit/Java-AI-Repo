#!/bin/sh
# Writes runtime config from env vars (set by the Helm chart from the ConfigMap / ExternalSecret).
set -e
cat > /usr/share/nginx/html/config.js <<CFG
window.__APP_CONFIG__ = {
  authMode: '${AUTH_MODE:-okta}',
  oktaIssuer: '${OKTA_ISSUER}',
  oktaClientId: '${OKTA_SPA_CLIENT_ID}',
  bffBaseUrl: '${BFF_BASE_URL:-}'
};
CFG
exec nginx -g 'daemon off;'
