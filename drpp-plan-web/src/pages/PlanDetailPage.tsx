import { useMutation, useQuery } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { useParams } from 'react-router';
import { bff, type AskResponse } from '../api/bff';
import { useAuth } from '../auth/auth';

type Turn = { question: string; reply: AskResponse };

export function PlanDetailPage() {
  const { id = '' } = useParams();
  const auth = useAuth();
  const plan = useQuery({ queryKey: ['plan', id, auth.roles], queryFn: () => bff.getPlan(auth.authHeaders, id) });
  const [question, setQuestion] = useState('');
  const [turns, setTurns] = useState<Turn[]>([]);
  const [conversationId, setConversationId] = useState<string>();

  const ask = useMutation({
    mutationFn: (q: string) => bff.ask(auth.authHeaders, id, q, conversationId),
    onSuccess: (reply, q) => {
      setTurns((t) => [...t, { question: q, reply }]);
      setConversationId(reply.conversationId ?? conversationId);
      setQuestion('');
    },
  });
  const upload = useMutation({ mutationFn: (f: File) => bff.uploadDocument(auth.authHeaders, id, f) });

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (question.trim()) ask.mutate(question.trim());
  };

  if (plan.isLoading) return <p className="page">Loading…</p>;
  if (plan.error || !plan.data) return <p className="page error">{(plan.error as Error)?.message ?? 'Not found'}</p>;
  const p = plan.data;

  return (
    <main className="page">
      <h1>{p.planName}</h1>
      <p>{p.employerName} · {p.planType} · match {p.employerMatchPercent}% · auto-enroll {p.autoEnrollPercent ?? '-'}% · {p.vestingSchedule}</p>

      {auth.roles.includes('ASSOCIATE') && (
        <section className="card">
          <h2>Plan documents</h2>
          <p>Upload the plan document (PDF or Word) so the assistant can answer from it.</p>
          <input type="file" accept=".pdf,.doc,.docx,.txt" onChange={(e) => e.target.files?.[0] && upload.mutate(e.target.files[0])} />
          {upload.isPending && <p>Reading and indexing…</p>}
          {upload.data && <p>Indexed {upload.data.chunks} sections.</p>}
          {upload.error && <p className="error">{(upload.error as Error).message}</p>}
        </section>
      )}

      <section className="card">
        <h2>Ask the plan assistant</h2>
        {turns.map((t, i) => (
          <div key={i} className="turn">
            <p className="q">{t.question}</p>
            <p className={t.reply.blocked ? 'a blocked' : 'a'}>{t.reply.answer}</p>
            {!!t.reply.sources?.length && (
              <details><summary>Sources ({t.reply.sources.length})</summary>
                <ul>{t.reply.sources.map((s, j) => <li key={j}><b>{s.document}</b>: {s.excerpt}</li>)}</ul>
              </details>
            )}
            {t.reply.disclaimer && <p className="muted">{t.reply.disclaimer}</p>}
          </div>
        ))}
        <form onSubmit={submit} className="row">
          <input placeholder="For example: when does the employer match vest?" value={question} onChange={(e) => setQuestion(e.target.value)} />
          <button disabled={ask.isPending}>{ask.isPending ? 'Thinking…' : 'Ask'}</button>
        </form>
        {ask.error && <p className="error">{(ask.error as Error).message}</p>}
      </section>
    </main>
  );
}
