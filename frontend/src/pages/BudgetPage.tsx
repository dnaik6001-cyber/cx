import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { responseError } from '../auth/api';
import { useAuth } from '../auth/AuthContext';
import { formatAmount } from '../budget/format';
import { BudgetOverview, CategoryProgress } from '../budget/types';

const categories = [
  ['HOUSING', 'Housing'], ['FOOD', 'Food & dining'], ['TRANSPORT', 'Transport'],
  ['UTILITIES', 'Utilities'], ['HEALTH', 'Health'], ['EDUCATION', 'Education'],
  ['ENTERTAINMENT', 'Entertainment'], ['SHOPPING', 'Shopping'],
  ['TRAVEL', 'Travel'], ['OTHER', 'Other'],
] as const;

const currentMonth = () => {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
};

type BudgetState =
  | { status: 'loading' }
  | { status: 'ready'; budget: BudgetOverview }
  | { status: 'missing' }
  | { status: 'error'; message: string };

export default function BudgetPage() {
  const { authenticatedFetch, status } = useAuth();
  const [month, setMonth] = useState(currentMonth);
  const [budgetState, setBudgetState] = useState<BudgetState>({ status: 'loading' });
  const [totalLimit, setTotalLimit] = useState('');
  const [rolloverEnabled, setRolloverEnabled] = useState(false);
  const [alertThreshold, setAlertThreshold] = useState('80');
  const [limits, setLimits] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [formStatus, setFormStatus] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const loadBudget = useCallback(async () => {
    setBudgetState({ status: 'loading' });
    try {
      const response = await authenticatedFetch(`/budgets/overview?month=${month}`);
      if (response.status === 400) {
        setBudgetState({ status: 'missing' });
        return;
      }
      if (!response.ok) throw new Error(await responseError(response));
      const payload = await response.json() as BudgetOverview;
      setBudgetState({ status: 'ready', budget: payload });
      setTotalLimit(payload.totalLimit);
      setRolloverEnabled(payload.rolloverEnabled);
      setAlertThreshold(payload.alertThreshold);
      setLimits(Object.fromEntries(payload.categories.map(item => [item.category, item.limit])));
    } catch (error) {
      setBudgetState({ status: 'error', message: error instanceof Error ? error.message : 'Unable to load budget' });
    }
  }, [authenticatedFetch, month]);

  useEffect(() => {
    if (status === 'authenticated') void loadBudget();
  }, [loadBudget, status]);

  async function saveBudget(event: FormEvent) {
    event.preventDefault();
    setFormError(null);
    setFormStatus(null);
    setSaving(true);
    try {
      const response = await authenticatedFetch('/budgets', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          month,
          totalLimit,
          rolloverEnabled,
          alertThreshold,
          categories: Object.entries(limits)
            .filter(([, limit]) => limit !== '')
            .map(([category, limit]) => ({ category, limit })),
        }),
      });
      if (!response.ok) throw new Error(await responseError(response));
      setFormStatus('Budget saved.');
      await loadBudget();
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Unable to save budget');
    } finally {
      setSaving(false);
    }
  }

  async function acknowledgeAlert(id: string) {
    const response = await authenticatedFetch(`/budgets/alerts/${id}/acknowledge`, { method: 'POST' });
    if (!response.ok) {
      setFormError(await responseError(response));
      return;
    }
    await loadBudget();
  }

  async function deleteBudget() {
    setFormError(null);
    const response = await authenticatedFetch(`/budgets?month=${month}`, { method: 'DELETE' });
    if (!response.ok) {
      setFormError(await responseError(response));
      return;
    }
    setFormStatus('Budget deleted.');
    setTotalLimit('');
    setLimits({});
    setBudgetState({ status: 'missing' });
  }

  const budget = budgetState.status === 'ready' ? budgetState.budget : null;
  const alerts = budget?.alerts ?? [];

  return (
    <main className="min-h-screen bg-slate-50 px-5 py-6 text-ink sm:px-10 sm:py-10">
      <div className="mx-auto max-w-6xl">
        <header className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <Link className="text-sm font-medium text-forest" to="/">FinPilot AI</Link>
            <h1 className="mt-2 text-3xl font-semibold">Budgets</h1>
          </div>
          <label className="flex items-center gap-2 text-sm text-slate-600">
            Month
            <input className="input max-w-[170px]" type="month" value={month} onChange={event => setMonth(event.target.value)} />
          </label>
        </header>

        {budgetState.status === 'loading' && <p className="mt-8 text-slate-600" role="status">Loading budget...</p>}
        {budgetState.status === 'error' && <p className="mt-8 text-red-700" role="alert">{budgetState.message}</p>}

        {budget && (
          <section className="mt-6 grid gap-4 sm:grid-cols-3">
            <div className="rounded-2xl border border-slate-200 bg-white p-5">
              <p className="text-sm text-slate-500">Spent</p>
              <p className="mt-2 text-2xl font-semibold">{formatAmount(budget.spent, budget.currencyCode)}</p>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5">
              <p className="text-sm text-slate-500">Remaining</p>
              <p className="mt-2 text-2xl font-semibold">{formatAmount(budget.remaining, budget.currencyCode)}</p>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5">
              <p className="text-sm text-slate-500">Used</p>
              <p className="mt-2 text-2xl font-semibold">{budget.percentUsed}%</p>
              <p className={`mt-2 text-sm ${budget.status === 'EXCEEDED' ? 'text-red-700' : budget.status === 'WARNING' ? 'text-amber-700' : 'text-forest'}`}>
                {budget.status.replace('_', ' ')}
              </p>
            </div>
          </section>
        )}

        {alerts.length > 0 && (
          <section className="mt-6 rounded-2xl border border-amber-200 bg-amber-50 p-5">
            <h2 className="font-semibold">Budget alerts</h2>
            <div className="mt-3 space-y-2">
              {alerts.map(alert => (
                <div key={alert.id} className="flex items-center justify-between gap-3">
                  <p className="text-sm">{alert.type === 'OVERALL' ? 'Overall budget' : alert.category} reached {alert.spentPercent}%.</p>
                  <button className="button-secondary" onClick={() => void acknowledgeAlert(alert.id)}>Acknowledge</button>
                </div>
              ))}
            </div>
          </section>
        )}

        {budget && (
          <section className="mt-6 rounded-2xl border border-slate-200 bg-white p-5">
            <h2 className="font-semibold">Category progress</h2>
            {budget.categories.length === 0 ? <p className="mt-4 text-sm text-slate-500">No category limits configured.</p> : (
              <div className="mt-4 space-y-4">
                {budget.categories.map((item: CategoryProgress) => (
                  <div key={item.category}>
                    <div className="flex justify-between gap-3 text-sm">
                      <span className="font-medium">{item.categoryName}</span>
                      <span>{formatAmount(item.spent, budget.currencyCode)} / {formatAmount(item.effectiveLimit, budget.currencyCode)}</span>
                    </div>
                    <div className="mt-2 h-2 overflow-hidden rounded-full bg-slate-100">
                      <div className={`h-full ${item.status === 'EXCEEDED' ? 'bg-red-600' : item.status === 'WARNING' ? 'bg-amber-500' : 'bg-forest'}`}
                        style={{ width: `${Math.min(Number(item.percentUsed), 100)}%` }} />
                    </div>
                    {Number(item.rollover) > 0 && <p className="mt-1 text-xs text-slate-500">Includes {formatAmount(item.rollover, budget.currencyCode)} rollover.</p>}
                  </div>
                ))}
              </div>
            )}
          </section>
        )}

        <section className="mt-6 rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-semibold">{budget ? 'Edit budget' : 'Create budget'}</h2>
            {budget && <button className="button-secondary" onClick={() => void deleteBudget()}>Delete budget</button>}
          </div>
          <form className="mt-5" onSubmit={saveBudget}>
            <div className="grid gap-4 sm:grid-cols-3">
              <label className="text-sm">Monthly total limit
                <input className="input mt-1" inputMode="decimal" value={totalLimit} onChange={event => setTotalLimit(event.target.value)} required />
              </label>
              <label className="text-sm">Alert threshold
                <input className="input mt-1" inputMode="decimal" value={alertThreshold} onChange={event => setAlertThreshold(event.target.value)} required />
              </label>
              <label className="mt-6 flex items-center gap-2 text-sm">
                <input type="checkbox" checked={rolloverEnabled} onChange={event => setRolloverEnabled(event.target.checked)} />
                Enable category rollover
              </label>
            </div>
            <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {categories.map(([code, name]) => (
                <label key={code} className="text-sm">{name}
                  <input className="input mt-1" inputMode="decimal" placeholder="Limit"
                    value={limits[code] ?? ''} onChange={event => setLimits({ ...limits, [code]: event.target.value })} />
                </label>
              ))}
            </div>
            <button className="button-primary mt-5" disabled={saving}>{saving ? 'Saving...' : 'Save budget'}</button>
          </form>
          {formError && <p className="mt-4 text-sm text-red-700" role="alert">{formError}</p>}
          {formStatus && <p className="mt-4 text-sm text-forest" role="status">{formStatus}</p>}
        </section>
      </div>
    </main>
  );
}
