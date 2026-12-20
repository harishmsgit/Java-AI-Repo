import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { Link } from 'react-router';
import { bff, type Plan } from '../api/bff';
import { useAuth } from '../auth/auth';
import { useSession } from '../auth/useSession';

const EMPTY: Plan = {
  employerId: '',
  planName: '',
  planType: '401(k)',
  effectiveDate: '2027-01-01',
  employerMatchPercent: 4,
  autoEnrollPercent: 3,
  vestingSchedule: '3-year cliff',
};

export function PlansPage() {
  const auth = useAuth();
  const session = useSession();
  const employers = session.data?.user?.employers ?? [];
  const qc = useQueryClient();
  const canCreate = auth.roles.some((r) => r === 'TPA' || r === 'ASSOCIATE');
  const plans = useQuery({ queryKey: ['plans', auth.roles], queryFn: () => bff.listPlans(auth.authHeaders) });
  const [form, setForm] = useState<Plan>(EMPTY);
  const create = useMutation({
    mutationFn: (p: Plan) => bff.createPlan(auth.authHeaders, p),
    onSuccess: () => {
      setForm(EMPTY);
      qc.invalidateQueries({ queryKey: ['plans'] });
    },
  });

  const set = <K extends keyof Plan>(k: K, v: Plan[K]) => setForm({ ...form, [k]: v });
  const submit = (e: FormEvent) => {
    e.preventDefault();
    create.mutate(form);
  };

  return (
    <main className="page">
      <h1>Retirement plans</h1>
      {plans.isLoading && <p>Loading plans…</p>}
      {plans.error && <p className="error">{(plans.error as Error).message}</p>}
      <table>
        <thead>
          <tr><th>Plan</th><th>Employer</th><th>Type</th><th>Match</th><th>Vesting</th><th>Status</th></tr>
        </thead>
        <tbody>
          {plans.data?.map((p) => (
            <tr key={p.id}>
              <td><Link to={`/plans/${p.id}`}>{p.planName}</Link></td>
              <td>{p.employerName}</td>
              <td>{p.planType}</td>
              <td>{p.employerMatchPercent}%</td>
              <td>{p.vestingSchedule}</td>
              <td>{p.status}</td>
            </tr>
          ))}
        </tbody>
      </table>

      {canCreate && (
        <form className="card" onSubmit={submit}>
          <h2>New plan</h2>
          <label>Employer
            <select required value={form.employerId} onChange={(e) => set('employerId', e.target.value)}>
              <option value="">Choose an employer</option>
              {employers.map((e) => <option key={e.employerId} value={e.employerId}>{e.legalName}</option>)}
            </select>
          </label>
          <label>Plan name<input required value={form.planName} onChange={(e) => set('planName', e.target.value)} /></label>
          <label>Type
            <select value={form.planType} onChange={(e) => set('planType', e.target.value as Plan['planType'])}>
              <option>401(k)</option><option>403(b)</option><option>457(b)</option>
            </select>
          </label>
          <label>Effective date<input type="date" required value={form.effectiveDate} onChange={(e) => set('effectiveDate', e.target.value)} /></label>
          <label>Employer match %<input type="number" min={0} max={100} value={form.employerMatchPercent} onChange={(e) => set('employerMatchPercent', Number(e.target.value))} /></label>
          <label>Auto-enroll %<input type="number" min={0} max={100} value={form.autoEnrollPercent ?? ''} onChange={(e) => set('autoEnrollPercent', Number(e.target.value))} /></label>
          <label>Vesting
            <select value={form.vestingSchedule} onChange={(e) => set('vestingSchedule', e.target.value as Plan['vestingSchedule'])}>
              <option>Immediate</option><option>3-year cliff</option><option>6-year graded</option>
            </select>
          </label>
          <button disabled={create.isPending}>{create.isPending ? 'Saving…' : 'Create plan'}</button>
          {create.error && <p className="error">{(create.error as Error).message}</p>}
        </form>
      )}
    </main>
  );
}
