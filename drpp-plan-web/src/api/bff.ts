import { config } from '../config';

/** UI shapes = the "bff" side of schemaMapping.json. */
export type Plan = {
  id?: string;
  employerName: string;
  planName: string;
  planType: '401(k)' | '403(b)' | '457(b)';
  status?: 'Draft' | 'Active' | 'Closed';
  effectiveDate: string;
  employerMatchPercent: number;
  autoEnrollPercent?: number;
  vestingSchedule: 'Immediate' | '3-year cliff' | '6-year graded';
  tpaFirmId?: string;
};

export type AskResponse = {
  answer: string;
  sources?: { document: string; excerpt: string; score?: number }[];
  disclaimer?: string;
  blocked?: boolean;
};

type Headers = () => Promise<Record<string, string>>;

async function call<T>(headers: Headers, path: string, init: RequestInit = {}): Promise<T> {
  const res = await fetch(`${config.bffBaseUrl}${path}`, {
    ...init,
    headers: { ...(init.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }),
               ...(await headers()), ...(init.headers ?? {}) },
  });
  if (!res.ok) {
    const problem = await res.json().catch(() => ({}));
    const detail = problem.violations?.join(' ') ?? problem.detail ?? res.statusText;
    throw new Error(detail);
  }
  return res.json() as Promise<T>;
}

export const bff = {
  listPlans: (h: Headers) => call<Plan[]>(h, '/bff/v1/plans'),
  getPlan: (h: Headers, id: string) => call<Plan>(h, `/bff/v1/plans/${encodeURIComponent(id)}`),
  createPlan: (h: Headers, plan: Plan) =>
    call<Plan>(h, '/bff/v1/plans', { method: 'POST', body: JSON.stringify(plan) }),
  uploadDocument: (h: Headers, id: string, file: File) => {
    const form = new FormData();
    form.append('file', file);
    return call<{ chunks: number }>(h, `/bff/v1/plans/${encodeURIComponent(id)}/documents`, {
      method: 'POST',
      body: form,
    });
  },
  ask: (h: Headers, id: string, question: string, conversationId?: string) =>
    call<AskResponse & { conversationId?: string }>(h, `/bff/v1/plans/${encodeURIComponent(id)}/ask`, {
      method: 'POST',
      body: JSON.stringify({ question, conversationId }),
    }),
};
