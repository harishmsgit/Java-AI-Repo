import { Link, Route, Routes } from 'react-router';
import { useAuth } from './auth/auth';
import { config, ROLES, type Role } from './config';
import { PlanDetailPage } from './pages/PlanDetailPage';
import { PlansPage } from './pages/PlansPage';

export function App() {
  const auth = useAuth();

  if (!auth.ready) return <p className="page">Loading…</p>;
  if (!auth.signedIn) {
    return (
      <main className="page center">
        <h1>DRPP Plan Portal</h1>
        <button onClick={auth.signIn}>Sign in with Okta</button>
      </main>
    );
  }

  return (
    <>
      <header className="topbar">
        <Link to="/" className="brand">DRPP Plan Portal</Link>
        <span className="spacer" />
        {config.authMode === 'local' ? (
          <label>
            Acting as{' '}
            <select value={auth.devRole} onChange={(e) => auth.setDevRole(e.target.value as Role)}>
              {ROLES.map((r) => <option key={r}>{r}</option>)}
            </select>
          </label>
        ) : (
          <>
            <span>{auth.userName} · {auth.roles.join(', ') || 'no role'}</span>
            <button className="link" onClick={auth.signOut}>Sign out</button>
          </>
        )}
      </header>
      <Routes>
        <Route path="/" element={<PlansPage />} />
        <Route path="/plans/:id" element={<PlanDetailPage />} />
        <Route path="/login/callback" element={<PlansPage />} />
      </Routes>
    </>
  );
}
