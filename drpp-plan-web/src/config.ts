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
