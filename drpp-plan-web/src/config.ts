export type AppConfig = {
  authMode: 'local' | 'okta';
  oktaIssuer: string;
  oktaClientId: string;
  bffBaseUrl: string;
};

declare global {
  interface Window {
    __APP_CONFIG__: AppConfig;
  }
}

export const config: AppConfig = window.__APP_CONFIG__;
export type Role = 'TPA' | 'FP' | 'ASSOCIATE';
export const ROLES: Role[] = ['TPA', 'FP', 'ASSOCIATE'];

/** Local mode only: the fictional users seeded in ccm-user-management (db/seed-local). */
export const DEV_USERS: { email: string; role: Role; label: string }[] = [
  { email: 'associate@local.test', role: 'ASSOCIATE', label: 'Asha (Associate)' },
  { email: 'tpa@local.test', role: 'TPA', label: 'Tariq (TPA)' },
  { email: 'fp@local.test', role: 'FP', label: 'Fiona (FP)' },
  { email: 'pending@local.test', role: 'TPA', label: 'Pat (TPA, pending)' },
];
