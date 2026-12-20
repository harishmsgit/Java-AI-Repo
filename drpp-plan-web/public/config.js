// Local development defaults. In the container this file is regenerated from env vars
// (see docker-entrypoint.sh), so the same image runs in dev, stage and prod.
window.__APP_CONFIG__ = {
  authMode: 'local',            // 'local' = no Okta, pick a role; 'okta' = real login
  oktaIssuer: 'https://YOUR_OKTA_DOMAIN/oauth2/default',
  oktaClientId: 'REPLACE_ME_SPA_CLIENT_ID',
  bffBaseUrl: '',
};
