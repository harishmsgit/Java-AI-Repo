import { OktaAuth } from '@okta/okta-auth-js';
import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { config, ROLES, type Role } from '../config';

/**
 * Okta login with Authorization Code + PKCE (no client secret in the browser).
 * The access token is a JWT; its "groups" claim (RP_TPA, RP_FP, RP_ASSOCIATE) gives the roles.
 * In authMode 'local' there is no Okta: you pick a role and it is sent as X-Dev-Role.
 */
export const oktaAuth =
  config.authMode === 'okta'
    ? new OktaAuth({
        issuer: config.oktaIssuer,
        clientId: config.oktaClientId,
        redirectUri: `${window.location.origin}/login/callback`,
        scopes: ['openid', 'profile', 'email', 'groups', 'plans.read', 'plans.write', 'plans.ask'],
        pkce: true,
      })
    : null;

type AuthState = {
  ready: boolean;
  signedIn: boolean;
  userName: string;
  roles: Role[];
  devRole: Role;
  setDevRole: (r: Role) => void;
  signIn: () => void;
  signOut: () => void;
  authHeaders: () => Promise<Record<string, string>>;
};

const AuthContext = createContext<AuthState | null>(null);

const GROUP_TO_ROLE: Record<string, Role> = { RP_TPA: 'TPA', RP_FP: 'FP', RP_ASSOCIATE: 'ASSOCIATE' };

export function AuthProvider({ children }: { children: ReactNode }) {
  const [ready, setReady] = useState(false);
  const [signedIn, setSignedIn] = useState(false);
  const [userName, setUserName] = useState('');
  const [roles, setRoles] = useState<Role[]>([]);
  const [devRole, setDevRole] = useState<Role>('ASSOCIATE');

  useEffect(() => {
    if (!oktaAuth) {
      setSignedIn(true);
      setUserName('Local developer');
      setReady(true);
      return;
    }
    (async () => {
      if (oktaAuth.isLoginRedirect()) {
        await oktaAuth.handleLoginRedirect();
      }
      const token = await oktaAuth.tokenManager.get('accessToken');
      const claims = token && 'claims' in token ? token.claims : undefined;
      if (claims) {
        const groups = (claims.groups as string[] | undefined) ?? [];
        setRoles(groups.map((g) => GROUP_TO_ROLE[g]).filter(Boolean));
        setUserName(String(claims.sub));
        setSignedIn(true);
      }
      setReady(true);
    })();
  }, []);

  const value: AuthState = {
    ready,
    signedIn,
    userName,
    roles: oktaAuth ? roles : [devRole],
    devRole,
    setDevRole: (r) => (ROLES.includes(r) ? setDevRole(r) : undefined),
    signIn: () => void oktaAuth?.signInWithRedirect(),
    signOut: () => void oktaAuth?.signOut(),
    authHeaders: async (): Promise<Record<string, string>> => {
      if (!oktaAuth) return { 'X-Dev-Role': devRole };
      const token = oktaAuth.getAccessToken();
      return token ? { Authorization: `Bearer ${token}` } : {};
    },
  };
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
