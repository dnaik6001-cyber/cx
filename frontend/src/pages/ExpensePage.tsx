import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart,
  ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import { responseError } from '../auth/api';
import { useAuth } from '../auth/AuthContext';
import { amountForChart, formatMoney } from '../expense/format';
import { ExpenseCategory, ExpenseCategoryCode, ExpenseOverview, ExpenseRecord } from '../expense/types';

const colors = ['#146c50', '#55977a', '#8abca1', '#d4a444', '#9b7abd', '#b75d69', '#5782a6', '#83944d', '#d58a50', '#7d7d7d'];
const currentMonth = () => {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
};
const today = () => {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
};

type OverviewState =
  | { status: 'loading' }
  | { status: 'ready'; overview: ExpenseOverview }
  | { status: 'error'; message: string };

export default function ExpensePage() {
  const { authenticatedFetch, status } = useAuth();
  const [month, setMonth] = useState(currentMonth);
  const [overviewState, setOverviewState] = useState<OverviewState>({ status: 'loading' });
  const [categories, setCategories] = useState<ExpenseCategory[]>([]);
  const [history, setHistory] = useState<ExpenseRecord[]>([]);
  const [activeForm, setActiveForm] = useState<'one-time' | 'recurring'>('one-time');
  const [formError, setFormError] = useState<string | null>(null);
  const [formStatus, setFormStatus] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [entry, setEntry] = useState({ category: '' as ExpenseCategoryCode | '', description: '', amount: '', expenseDate: today() });
  const [recurring, setRecurring] = useState({ category: '' as ExpenseCategoryCode | '', description: '', amount: '', startDate: today(), endDate: '' });

  const loadDashboard = useCallback(async () => {
    setOverviewState({ status: 'loading' });
    try {
      const [overviewRes, historyRes, categoriesRes] = await Promise.all([
        authenticatedFetch(`/expenses/overview?month=${month}`),
        authenticatedFetch(`/expenses/history?fromMonth=${month}&toMonth=${month}`),
        authenticatedFetch('/expenses/categories'),
      ]);
      if (!overviewRes.ok) throw new Error(await responseError(overviewRes));
      if (!historyRes.ok) throw new Error(await responseError(historyRes));
      if (!categoriesRes.ok) throw new Error(await responseError(categoriesRes));
      setOverviewState({ status: 'ready', overview: await overviewRes.json() });
      setHistory(await historyRes.json());
      setCategories(await categoriesRes.json());
    } catch (error) {
      setOverviewState({ status: 'error', message: error instanceof Error ? error.message : 'Unable to load expenses' });
    }
  }, [authenticatedFetch, month]);

  useEffect(() => {
    if (status === 'authenticated') void loadDashboard();
  }, [loadDashboard, status]);

  const overview = overviewState.status === 'ready' ? overviewState.overview : null;
  const categoryChart = useMemo(() => overview?.categoryTotals
    .map(item => ({ ...item, chartAmount: amountForChart(item.amount) }))
    .filter(item => item.chartAmount > 0) ?? [], [overview]);
  const monthlyChart = useMemo(() => overview?.monthlyTotals
    .map(item => ({ month: item.month.slice(5), chartAmount: amountForChart(item.amount) })) ?? [], [overview]);

  function clearMessages() {
    setFormError(null);
    setFormStatus(null);
  }

  async function saveEntry(event: FormEvent) {
    event.preventDefault();
    clearMessages();
    if (!entry.category) { setFormError('Choose an expense category.'); return; }
    setSubmitting(true);
    try {
      const endpoint = editingId ? `/expenses/one-time/${editingId}` : '/expenses/one-time';
      const response = await authenticatedFetch(endpoint, {
        method: editingId ? 'PUT' : 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(entry),
      });
      if (!response.ok) throw new Error(await responseError(response));
      setEntry({ category: '', description: '', amount: '', expenseDate: today() });
      setEditingId(null);
      setFormStatus('Expense entry saved.');
      await loadDashboard();
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Unable to save expense');
    } finally { setSubmitting(false); }
  }

  async function saveRecurring(event: FormEvent) {
    event.preventDefault();
    clearMessages();
    if (!recurring.category) { setFormError('Choose an expense category.'); return; }
    setSubmitting(true);
    try {
      const response = await authenticatedFetch('/expenses/recurring', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ ...recurring, endDate: recurring.endDate || null }),
      });
      if (!response.ok) throw new Error(await responseError(response));
      setRecurring({ category: '', description: '', amount: '', startDate: today(), endDate: '' });
      setFormStatus('Recurring expense added.');
      await loadDashboard();
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Unable to save recurring expense');
    } finally { setSubmitting(false); }
  }

  async function deleteEntry(id: string) {
    clearMessages();
    const response = await authenticatedFetch(`/expenses/one-time/${id}`, { method: 'DELETE' });
    if (!response.ok) { setFormError(await responseError(response)); return; }
    setFormStatus('Expense entry deleted.');
    await loadDashboard();
  }

  function editEntry(record: ExpenseRecord) {
    setActiveForm('one-time');
    setEditingId(record.id);
    setEntry({ category: record.category, description: record.description, amount: record.amount, expenseDate: record.expenseDate });
  }

  async function stopRecurring(id: string) {
    clearMessages();
    const response = await authenticatedFetch(`/expenses/recurring/${id}`, { method: 'DELETE' });
    if (!response.ok) { setFormError(await responseError(response)); return; }
    setFormStatus('Recurring expense stopped.');
    await loadDashboard();
  }

  return (
    <main className="min-h-screen bg-slate-50 px-5 py-6 text-ink sm:px-10 sm:py-10">
      <div className="mx-auto max-w-6xl">
        <header className="flex flex-wrap items-center justify-between gap-3">
          <div><Link className="text-sm font-medium text-forest" to="/">FinPilot AI</Link><h1 className="mt-2 text-3xl font-semibold">Expenses</h1></div>
          <label className="flex items-center gap-2 text-sm text-slate-600">Month
            <input className="input max-w-[170px]" type="month" value={month} max={currentMonth()} onChange={event => setMonth(event.target.value)} />
          </label>
        </header>

        {overviewState.status === 'loading' && <p className="mt-8 text-slate-600" role="status">Loading expenses...</p>}
        {overviewState.status === 'error' && <p className="mt-8 text-red-700" role="alert">{overviewState.message}</p>}
        {overview && (
          <>
            <section className="mt-6 grid gap-4 sm:grid-cols-2">
              <div className="rounded-2xl border border-slate-200 bg-white p-6">
                <p className="text-sm text-slate-500">Spent in {overview.selectedMonth}</p>
                <p className="mt-2 text-3xl font-semibold">{formatMoney(overview.selectedMonthTotal, overview.currencyCode)}</p>
              </div>
              <div className="rounded-2xl border border-slate-200 bg-white p-6">
                <p className="text-sm font-medium">Chart legend</p>
                <p className="mt-2 text-sm text-slate-600">Category and monthly spending totals</p>
              </div>
            </section>

            <section className="mt-6 grid gap-4 lg:grid-cols-2">
              <div className="h-72 rounded-2xl border border-slate-200 bg-white p-4">
                {categoryChart.length ? <ResponsiveContainer width="100%" height="100%">
                  <PieChart><Pie data={categoryChart} dataKey="chartAmount" nameKey="categoryName" cx="50%" cy="50%" outerRadius={82}>
                    {categoryChart.map((item, index) => <Cell key={item.category} fill={colors[index % colors.length]} />)}
                  </Pie><Tooltip /><Legend /></PieChart>
                </ResponsiveContainer> : <p className="grid h-full place-items-center text-slate-500">No spending in this period.</p>}
              </div>
              <div className="h-72 rounded-2xl border border-slate-200 bg-white p-4">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={monthlyChart}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="month" /><YAxis /><Tooltip /><Bar dataKey="chartAmount" fill="#146c50" /></BarChart>
                </ResponsiveContainer>
              </div>
            </section>

            <section className="mt-6 grid gap-6 lg:grid-cols-[360px_1fr]">
              <div className="rounded-2xl border border-slate-200 bg-white p-5">
                <div className="flex gap-2">
                  <button className={activeForm === 'one-time' ? 'button-primary' : 'button-secondary'} onClick={() => { setActiveForm('one-time'); setEditingId(null); }}>One-time</button>
                  <button className={activeForm === 'recurring' ? 'button-primary' : 'button-secondary'} onClick={() => setActiveForm('recurring')}>Recurring</button>
                </div>
                {activeForm === 'one-time' ? (
                  <form className="mt-5 space-y-4" onSubmit={saveEntry}>
                    <label className="block text-sm">Category<select className="input mt-1" value={entry.category} onChange={event => setEntry({ ...entry, category: event.target.value as ExpenseCategoryCode })}><option value="">Choose category</option>{categories.map(category => <option key={category.code} value={category.code}>{category.name}</option>)}</select></label>
                    <label className="block text-sm">Description<input className="input mt-1" maxLength={120} value={entry.description} onChange={event => setEntry({ ...entry, description: event.target.value })} required /></label>
                    <label className="block text-sm">Amount<input className="input mt-1" inputMode="decimal" value={entry.amount} onChange={event => setEntry({ ...entry, amount: event.target.value })} required /></label>
                    <label className="block text-sm">Expense date<input className="input mt-1" type="date" max={today()} value={entry.expenseDate} onChange={event => setEntry({ ...entry, expenseDate: event.target.value })} required /></label>
                    <button className="button-primary w-full" disabled={submitting}>{submitting ? 'Saving...' : editingId ? 'Update expense' : 'Add expense'}</button>
                  </form>
                ) : (
                  <form className="mt-5 space-y-4" onSubmit={saveRecurring}>
                    <label className="block text-sm">Category<select className="input mt-1" value={recurring.category} onChange={event => setRecurring({ ...recurring, category: event.target.value as ExpenseCategoryCode })}><option value="">Choose category</option>{categories.map(category => <option key={category.code} value={category.code}>{category.name}</option>)}</select></label>
                    <label className="block text-sm">Description<input className="input mt-1" maxLength={120} value={recurring.description} onChange={event => setRecurring({ ...recurring, description: event.target.value })} required /></label>
                    <label className="block text-sm">Amount<input className="input mt-1" inputMode="decimal" value={recurring.amount} onChange={event => setRecurring({ ...recurring, amount: event.target.value })} required /></label>
                    <label className="block text-sm">Start date<input className="input mt-1" type="date" value={recurring.startDate} onChange={event => setRecurring({ ...recurring, startDate: event.target.value })} required /></label>
                    <label className="block text-sm">End date <span className="text-slate-400">(optional)</span><input className="input mt-1" type="date" value={recurring.endDate} onChange={event => setRecurring({ ...recurring, endDate: event.target.value })} /></label>
                    <button className="button-primary w-full" disabled={submitting}>{submitting ? 'Saving...' : 'Add recurring expense'}</button>
                  </form>
                )}
                {formError && <p className="mt-4 text-sm text-red-700" role="alert">{formError}</p>}
                {formStatus && <p className="mt-4 text-sm text-forest" role="status">{formStatus}</p>}
              </div>

              <div className="space-y-6">
                <div className="rounded-2xl border border-slate-200 bg-white p-5">
                  <h2 className="font-semibold">Expense history</h2>
                  {history.length === 0 ? <p className="mt-4 text-sm text-slate-500">No expenses in this month.</p> : (
                    <ul className="mt-4 divide-y divide-slate-100">
                      {history.map(record => <li key={record.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                        <div><p className="font-medium">{record.description}</p><p className="text-xs text-slate-500">{record.categoryName} · {record.expenseDate}{record.recurring ? ' · Recurring' : ''}</p></div>
                        <div className="flex items-center gap-2"><p className="font-medium">{formatMoney(record.amount, record.currencyCode)}</p>
                          {!record.recurring && <><button className="button-secondary" onClick={() => editEntry(record)}>Edit</button><button className="button-secondary" onClick={() => void deleteEntry(record.id)}>Delete</button></>}
                        </div>
                      </li>)}
                    </ul>
                  )}
                </div>

                <div className="rounded-2xl border border-slate-200 bg-white p-5">
                  <h2 className="font-semibold">Recurring schedules</h2>
                  {overview.recurringSchedules.length === 0 ? <p className="mt-4 text-sm text-slate-500">No recurring schedules.</p> : (
                    <ul className="mt-4 divide-y divide-slate-100">
                      {overview.recurringSchedules.map(schedule => <li key={schedule.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                        <div><p className="font-medium">{schedule.description}</p><p className="text-xs text-slate-500">{schedule.categoryName} · {schedule.startDate} to {schedule.endDate ?? 'ongoing'} · {schedule.active ? 'Active' : 'Stopped'}</p></div>
                        {schedule.active && <button className="button-secondary" onClick={() => void stopRecurring(schedule.id)}>Stop</button>}
                      </li>)}
                    </ul>
                  )}
                </div>
              </div>
            </section>
          </>
        )}
      </div>
    </main>
  );
}
