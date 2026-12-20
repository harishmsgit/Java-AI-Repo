import { Link, Route, Routes } from 'react-router';
import { useAuth } from './auth/auth';
import { ACCESS_MESSAGES, useSession } from './auth/useSession';
import { config, DEV_USERS } from './config';
import { PlanDetailPage } from './pages/PlanDetailPage';
import { PlansPage } from './pages/PlansPage';

export function App() {
  const auth = useAuth();
  const session = useSession();

  if (!auth.ready) return <p className="page">Loading…</p>;
  if (!auth.signedIn) {
    return (
      <main className="page center">
        <h1>DRPP Plan Portal</h1>
        <button onClick={auth.signIn}>Sign in</button>
      </main>
    );
  }

  const user = session.data?.user;
  return (
    <>
      <header className="topbar">
        <Link to="/" className="brand">DRPP Plan Portal</Link>
        <span className="spacer" />
        {user && <span>{user.firstName} {user.lastName} · {user.role}</span>}
        {config.authMode === 'local' ? (
          <label>
            Signed in as{' '}
            <select value={auth.devUser} onChange={(e) => auth.setDevUser(e.target.value)}>
              {DEV_USERS.map((u) => <option key={u.email} value={u.email}>{u.label}</option>)}
            </select>
          </label>
        ) : (
          <button className="link" onClick={auth.signOut}>Sign out</button>
        )}
      </header>
      {session.isLoading && <p className="page">Checking your account…</p>}
      {session.error && <p className="page error">{(session.error as Error).message}</p>}
      {session.data && !session.data.allowed && (
        <main className="page center">
          <h1>We can't open the portal yet</h1>
          <p>{ACCESS_MESSAGES[session.data.reason ?? ''] ?? 'Please contact plan services.'}</p>
        </main>
      )}
      {session.data?.allowed && (
        <Routes>
          <Route path="/" element={<PlansPage />} />
          <Route path="/plans/:id" element={<PlanDetailPage />} />
          <Route path="/login/callback" element={<PlansPage />} />
        </Routes>
      )}
    </>
  );
}
