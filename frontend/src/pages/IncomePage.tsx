import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { responseError } from '../auth/api';
import { useAuth } from '../auth/AuthContext';
import { amountForChart, formatMoney } from '../income/format';
import {
  IncomeOverview,
  IncomeRecord,
  IncomeSource,
  IncomeSourceCode,
  isIncomeOverview,
  isIncomeRecord,
  isIncomeSource,
  isRecurringIncome,
  RecurringIncome,
} from '../income/types';

const sourceColors = ['#146c50', '#55977a', '#8abca1', '#d4a444', '#9b7abd'];
const currentMonth = () => {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
};
const today = () => {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
};

interface EntryForm {
  source: IncomeSourceCode | '';
  description: string;
  amount: string;
  incomeDate: string;
}

interface RecurringForm {
  source: IncomeSourceCode | '';
  description: string;
  amount: string;
  startDate: string;
  endDate: string;
}

const emptyEntryForm = (): EntryForm => ({
  source: '',
  description: '',
  amount: '',
  incomeDate: today(),
});

const emptyRecurringForm = (): RecurringForm => ({
  source: '',
  description: '',
  amount: '',
  startDate: today(),
  endDate: '',
});

type OverviewState =
  | { status: 'loading' }
  | { status: 'ready'; overview: IncomeOverview }
  | { status: 'error'; message: string };

export default function IncomePage() {
  const { authenticatedFetch, status } = useAuth();
  const [month, setMonth] = useState(currentMonth);
  const [sources, setSources] = useState<IncomeSource[]>([]);
  const [overviewState, setOverviewState] = useState<OverviewState>({ status: 'loading' });
  const [history, setHistory] = useState<IncomeRecord[]>([]);
  const [entryForm, setEntryForm] = useState<EntryForm>(emptyEntryForm);
  const [recurringForm, setRecurringForm] = useState<RecurringForm>(emptyRecurringForm);
  const [editingEntryId, setEditingEntryId] = useState<string | null>(null);
  const [editingRecurringId, setEditingRecurringId] = useState<string | null>(null);
  const [activeForm, setActiveForm] = useState<'one-time' | 'recurring'>('one-time');
  const [formError, setFormError] = useState<string | null>(null);
  const [formStatus, setFormStatus] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<string | null>(null);

  const loadDashboard = useCallback(async () => {
    setOverviewState({ status: 'loading' });
    try {
      const [overviewResponse, historyResponse, sourcesResponse] = await Promise.all([
        authenticatedFetch(`/income/overview?month=${month}`),
        authenticatedFetch(`/income/history?fromMonth=${month}&toMonth=${month}`),
        authenticatedFetch('/income/sources'),
      ]);
      if (!overviewResponse.ok) {
        throw new Error(await responseError(overviewResponse));
      }
      if (!historyResponse.ok) {
        throw new Error(await responseError(historyResponse));
      }
      if (!sourcesResponse.ok) {
        throw new Error(await responseError(sourcesResponse));
      }

      const [overviewPayload, historyPayload, sourcesPayload]: [unknown, unknown, unknown] =
        await Promise.all([
          overviewResponse.json(),
          historyResponse.json(),
          sourcesResponse.json(),
        ]);
      if (!isIncomeOverview(overviewPayload)
        || !Array.isArray(historyPayload)
        || !historyPayload.every(isIncomeRecord)
        || !Array.isArray(sourcesPayload)
        || !sourcesPayload.every(isIncomeSource)) {
        throw new Error('The server returned an invalid income response');
      }

      setOverviewState({ status: 'ready', overview: overviewPayload });
      setHistory(historyPayload);
      setSources(sourcesPayload);
    } catch (error) {
      setOverviewState({
        status: 'error',
        message: error instanceof Error ? error.message : 'Unable to load income',
      });
    }
  }, [authenticatedFetch, month]);

  useEffect(() => {
    if (status === 'authenticated') {
      void loadDashboard();
    }
  }, [loadDashboard, status]);

  const overview = overviewState.status === 'ready' ? overviewState.overview : null;
  const sourceChartData = useMemo(
    () => overview?.sourceTotals
      .map((item) => ({ ...item, chartAmount: amountForChart(item.amount) }))
      .filter((item) => item.chartAmount > 0) ?? [],
    [overview],
  );
  const monthlyChartData = useMemo(
    () => overview?.monthlyTotals.map((item) => ({
      month: item.month.slice(5),
      chartAmount: amountForChart(item.amount),
    })) ?? [],
    [overview],
  );

  function clearMessages() {
    setFormError(null);
    setFormStatus(null);
  }

  async function saveOneTimeIncome(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    clearMessages();
    if (!entryForm.source) {
      setFormError('Choose an income source.');
      return;
    }
    setSubmitting(true);
    try {
      const endpoint = editingEntryId
        ? `/income/one-time/${editingEntryId}`
        : '/income/one-time';
      const response = await authenticatedFetch(endpoint, {
        method: editingEntryId ? 'PUT' : 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          ...entryForm,
          amount: entryForm.amount,
        }),
      });
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      const result: unknown = await response.json();
      if (!isIncomeRecord(result)) {
        throw new Error('The server returned an invalid income entry');
      }
      setEntryForm(emptyEntryForm());
      setEditingEntryId(null);
      setFormStatus(editingEntryId ? 'Income entry updated.' : 'Income entry added.');
      await loadDashboard();
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Unable to save income');
    } finally {
      setSubmitting(false);
    }
  }

  async function saveRecurringIncome(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    clearMessages();
    if (!recurringForm.source) {
      setFormError('Choose an income source.');
      return;
    }
    setSubmitting(true);
    try {
      const endpoint = editingRecurringId
        ? `/income/recurring/${editingRecurringId}`
        : '/income/recurring';
      const response = await authenticatedFetch(endpoint, {
        method: editingRecurringId ? 'PUT' : 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          source: recurringForm.source,
          description: recurringForm.description,
          amount: recurringForm.amount,
          startDate: recurringForm.startDate,
          endDate: recurringForm.endDate || null,
        }),
      });
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      const result: unknown = await response.json();
      if (!isRecurringIncome(result)) {
        throw new Error('The server returned an invalid recurring income schedule');
      }
      setRecurringForm(emptyRecurringForm());
      setEditingRecurringId(null);
      setFormStatus(editingRecurringId ? 'Recurring income updated.' : 'Monthly income schedule added.');
      await loadDashboard();
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Unable to save recurring income');
    } finally {
      setSubmitting(false);
    }
  }

  function editIncome(entry: IncomeRecord) {
    setActiveForm('one-time');
    setEditingEntryId(entry.id);
    setEntryForm({
      source: entry.source,
      description: entry.description,
      amount: entry.amount,
      incomeDate: entry.incomeDate,
    });
    clearMessages();
  }

  function editRecurring(schedule: RecurringIncome) {
    setActiveForm('recurring');
    setEditingRecurringId(schedule.id);
    setRecurringForm({
      source: schedule.source,
      description: schedule.description,
      amount: schedule.amount,
      startDate: schedule.startDate,
      endDate: schedule.endDate ?? '',
    });
    clearMessages();
  }

  async function deleteItem(kind: 'one-time' | 'recurring', id: string, label: string) {
    if (!window.confirm(`Delete ${label}?`)) {
      return;
    }
    setPendingDelete(`${kind}:${id}`);
    clearMessages();
    try {
      const response = await authenticatedFetch(
        kind === 'one-time' ? `/income/one-time/${id}` : `/income/recurring/${id}`,
        { method: 'DELETE' },
      );
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      if (editingEntryId === id) {
        setEditingEntryId(null);
        setEntryForm(emptyEntryForm());
      }
      if (editingRecurringId === id) {
        setEditingRecurringId(null);
        setRecurringForm(emptyRecurringForm());
      }
      setFormStatus(kind === 'one-time'
        ? 'Income entry deleted.'
        : 'Monthly schedule stopped. Past income remains in history.');
      await loadDashboard();
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Unable to delete income');
    } finally {
      setPendingDelete(null);
    }
  }

  if (status !== 'authenticated') {
    return <Navigate to="/login" replace />;
  }

  return (
    <main className="min-h-screen bg-slate-50 px-5 py-6 text-ink sm:px-10 sm:py-10">
      <div className="mx-auto max-w-6xl">
        <header className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <p className="text-sm font-semibold uppercase tracking-[0.18em] text-forest">FinPilot AI</p>
            <h1 className="mt-2 text-3xl font-semibold tracking-tight sm:text-4xl">Income</h1>
            <p className="mt-2 text-sm text-slate-600">Manage income, review your history, and explore monthly trends.</p>
          </div>
          <Link className="button-secondary" to="/">Back to dashboard</Link>
        </header>

        <div className="mt-8 flex flex-wrap items-end justify-between gap-4">
          <label className="block text-sm font-medium" htmlFor="report-month">
            Monthly report
            <input
              className="input-field mt-2 w-52"
              id="report-month"
              max={currentMonth()}
              onChange={(event) => setMonth(event.target.value)}
              type="month"
              value={month}
            />
          </label>
          {overview && (
            <p className="text-sm text-slate-500">
              All values in {overview.currencyCode}. Recurring income is recorded once per due month.
            </p>
          )}
        </div>

        {overviewState.status === 'loading' && (
          <p className="mt-8 text-slate-600" role="status">Loading income...</p>
        )}
        {overviewState.status === 'error' && (
          <section className="mt-8 rounded-2xl border border-red-200 bg-white p-6">
            <p className="text-sm text-red-700" role="alert">{overviewState.message}</p>
            <button className="button-secondary mt-4" onClick={() => void loadDashboard()}>Try again</button>
          </section>
        )}

        {overview && (
          <>
            <section className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              <article className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                <p className="text-sm font-medium text-slate-500">Income in {overview.selectedMonth}</p>
                <p className="mt-3 text-3xl font-semibold tracking-tight">
                  {formatMoney(overview.selectedMonthTotal, overview.currencyCode)}
                </p>
                <p className="mt-2 text-sm text-slate-500">Including due recurring income</p>
              </article>
              <article className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                <p className="text-sm font-medium text-slate-500">Income sources</p>
                <p className="mt-3 text-3xl font-semibold tracking-tight">
                  {overview.sourceTotals.filter((item) => amountForChart(item.amount) > 0).length}
                </p>
                <p className="mt-2 text-sm text-slate-500">Sources with income this month</p>
              </article>
              <article className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                <p className="text-sm font-medium text-slate-500">Monthly schedules</p>
                <p className="mt-3 text-3xl font-semibold tracking-tight">
                  {overview.recurringSchedules.filter((item) => item.active).length}
                </p>
                <p className="mt-2 text-sm text-slate-500">Active recurring income streams</p>
              </article>
            </section>

            <section className="mt-6 grid gap-4 lg:grid-cols-2">
              <article className="min-w-0 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <h2 className="text-lg font-semibold">Income by month</h2>
                <p className="mt-1 text-sm text-slate-500">Last 12 months</p>
                {monthlyChartData.some((item) => item.chartAmount > 0) ? (
                  <div className="mt-5 h-64 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={monthlyChartData} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
                        <CartesianGrid strokeDasharray="3 3" vertical={false} />
                        <XAxis dataKey="month" tickLine={false} axisLine={false} />
                        <YAxis tickLine={false} axisLine={false} width={48} />
                        <Tooltip />
                        <Bar dataKey="chartAmount" name="Income" fill="#146c50" radius={[5, 5, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                ) : (
                  <p className="mt-6 rounded-xl bg-slate-50 p-5 text-sm text-slate-500">
                    No income has been recorded for this report period yet.
                  </p>
                )}
              </article>
              <article className="min-w-0 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <h2 className="text-lg font-semibold">Income by source</h2>
                <p className="mt-1 text-sm text-slate-500">{overview.selectedMonth}</p>
                {sourceChartData.length > 0 ? (
                  <div className="mt-5 h-64 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <PieChart>
                        <Pie
                          data={sourceChartData}
                          dataKey="chartAmount"
                          nameKey="sourceName"
                          innerRadius={52}
                          outerRadius={88}
                          paddingAngle={3}
                        >
                          {sourceChartData.map((item, index) => (
                            <Cell key={item.source} fill={sourceColors[index % sourceColors.length]} />
                          ))}
                        </Pie>
                        <Tooltip />
                        <Legend verticalAlign="bottom" height={32} />
                      </PieChart>
                    </ResponsiveContainer>
                  </div>
                ) : (
                  <p className="mt-6 rounded-xl bg-slate-50 p-5 text-sm text-slate-500">
                    Add income to see the source breakdown.
                  </p>
                )}
              </article>
            </section>

            <section className="mt-6 grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(320px,0.8fr)]">
              <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <h2 className="text-lg font-semibold">Income history</h2>
                    <p className="mt-1 text-sm text-slate-500">{month} · one-time entries and monthly occurrences</p>
                  </div>
                  <span className="rounded-full bg-mint px-3 py-1 text-xs font-medium text-forest">
                    {history.length} records
                  </span>
                </div>
                {history.length === 0 ? (
                  <p className="mt-6 rounded-xl bg-slate-50 p-5 text-sm text-slate-500">
                    No income in this month yet. Add an entry or a monthly schedule.
                  </p>
                ) : (
                  <div className="mt-5 overflow-x-auto">
                    <table className="w-full min-w-[560px] text-left text-sm">
                      <thead className="border-b border-slate-200 text-xs uppercase tracking-wide text-slate-500">
                        <tr>
                          <th className="py-3 pr-4 font-medium">Date</th>
                          <th className="py-3 pr-4 font-medium">Income</th>
                          <th className="py-3 pr-4 font-medium">Source</th>
                          <th className="py-3 pr-4 text-right font-medium">Amount</th>
                          <th className="py-3 font-medium">Actions</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {history.map((entry) => (
                          <tr key={entry.id}>
                            <td className="py-3 pr-4 text-slate-500">{entry.incomeDate}</td>
                            <td className="py-3 pr-4">
                              <span className="block font-medium">{entry.description}</span>
                              {entry.recurring && <span className="text-xs text-slate-500">Recurring</span>}
                            </td>
                            <td className="py-3 pr-4 text-slate-600">{entry.sourceName}</td>
                            <td className="py-3 pr-4 text-right font-medium">
                              {formatMoney(entry.amount, entry.currencyCode)}
                            </td>
                            <td className="py-3">
                              {entry.recurring ? (
                                <span className="text-xs text-slate-400">Schedule</span>
                              ) : (
                                <div className="flex gap-2">
                                  <button className="text-xs font-medium text-forest hover:underline" onClick={() => editIncome(entry)}>
                                    Edit
                                  </button>
                                  <button
                                    className="text-xs font-medium text-red-700 hover:underline"
                                    disabled={pendingDelete === `one-time:${entry.id}`}
                                    onClick={() => void deleteItem('one-time', entry.id, entry.description)}
                                  >
                                    Delete
                                  </button>
                                </div>
                              )}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </article>

              <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <div className="flex gap-2 border-b border-slate-200 pb-4">
                  <button
                    aria-pressed={activeForm === 'one-time'}
                    className={`rounded-full px-3 py-2 text-sm font-medium ${activeForm === 'one-time' ? 'bg-forest text-white' : 'text-slate-600 hover:bg-slate-100'}`}
                    onClick={() => {
                      setActiveForm('one-time');
                      setEditingRecurringId(null);
                      setRecurringForm(emptyRecurringForm());
                      clearMessages();
                    }}
                    type="button"
                  >
                    One-time
                  </button>
                  <button
                    aria-pressed={activeForm === 'recurring'}
                    className={`rounded-full px-3 py-2 text-sm font-medium ${activeForm === 'recurring' ? 'bg-forest text-white' : 'text-slate-600 hover:bg-slate-100'}`}
                    onClick={() => {
                      setActiveForm('recurring');
                      setEditingEntryId(null);
                      setEntryForm(emptyEntryForm());
                      clearMessages();
                    }}
                    type="button"
                  >
                    Monthly
                  </button>
                </div>

                {activeForm === 'one-time' ? (
                  <form className="mt-5 space-y-4" onSubmit={saveOneTimeIncome}>
                    <div>
                      <h2 className="text-lg font-semibold">
                        {editingEntryId ? 'Edit income' : 'Add income'}
                      </h2>
                      <p className="mt-1 text-sm text-slate-500">Record a single payment.</p>
                    </div>
                    <IncomeFields
                      amount={entryForm.amount}
                      description={entryForm.description}
                      onAmount={(amount) => setEntryForm((form) => ({ ...form, amount }))}
                      onDescription={(description) => setEntryForm((form) => ({ ...form, description }))}
                      onSource={(source) => setEntryForm((form) => ({ ...form, source }))}
                      source={entryForm.source}
                      sources={sources}
                    />
                    <div>
                      <label className="mb-2 block text-sm font-medium" htmlFor="income-date">Payment date</label>
                      <input
                        className="input-field"
                        id="income-date"
                        max={today()}
                        onChange={(event) => setEntryForm((form) => ({ ...form, incomeDate: event.target.value }))}
                        required
                        type="date"
                        value={entryForm.incomeDate}
                      />
                    </div>
                    {formError && <p className="text-sm text-red-700" role="alert">{formError}</p>}
                    {formStatus && <p className="text-sm text-forest" role="status">{formStatus}</p>}
                    <div className="flex gap-2">
                      <button className="button-primary flex-1" disabled={submitting} type="submit">
                        {submitting ? 'Saving...' : editingEntryId ? 'Save changes' : 'Add income'}
                      </button>
                      {editingEntryId && (
                        <button
                          className="button-secondary"
                          onClick={() => {
                            setEditingEntryId(null);
                            setEntryForm(emptyEntryForm());
                            clearMessages();
                          }}
                          type="button"
                        >
                          Cancel
                        </button>
                      )}
                    </div>
                  </form>
                ) : (
                  <form className="mt-5 space-y-4" onSubmit={saveRecurringIncome}>
                    <div>
                      <h2 className="text-lg font-semibold">
                        {editingRecurringId ? 'Edit monthly schedule' : 'Add monthly income'}
                      </h2>
                      <p className="mt-1 text-sm text-slate-500">
                        Each month is recorded once on the day of month matching the start date.
                      </p>
                    </div>
                    <IncomeFields
                      amount={recurringForm.amount}
                      description={recurringForm.description}
                      onAmount={(amount) => setRecurringForm((form) => ({ ...form, amount }))}
                      onDescription={(description) => setRecurringForm((form) => ({ ...form, description }))}
                      onSource={(source) => setRecurringForm((form) => ({ ...form, source }))}
                      source={recurringForm.source}
                      sources={sources}
                    />
                    <div>
                      <label className="mb-2 block text-sm font-medium" htmlFor="recurring-start">Starts on</label>
                      <input
                        className="input-field"
                        id="recurring-start"
                        onChange={(event) => setRecurringForm((form) => ({ ...form, startDate: event.target.value }))}
                        required
                        type="date"
                        value={recurringForm.startDate}
                      />
                    </div>
                    <div>
                      <label className="mb-2 block text-sm font-medium" htmlFor="recurring-end">
                        Ends on (optional)
                      </label>
                      <input
                        className="input-field"
                        id="recurring-end"
                        min={recurringForm.startDate}
                        onChange={(event) => setRecurringForm((form) => ({ ...form, endDate: event.target.value }))}
                        type="date"
                        value={recurringForm.endDate}
                      />
                    </div>
                    {formError && <p className="text-sm text-red-700" role="alert">{formError}</p>}
                    {formStatus && <p className="text-sm text-forest" role="status">{formStatus}</p>}
                    <div className="flex gap-2">
                      <button className="button-primary flex-1" disabled={submitting} type="submit">
                        {submitting ? 'Saving...' : editingRecurringId ? 'Save schedule' : 'Add monthly income'}
                      </button>
                      {editingRecurringId && (
                        <button
                          className="button-secondary"
                          onClick={() => {
                            setEditingRecurringId(null);
                            setRecurringForm(emptyRecurringForm());
                            clearMessages();
                          }}
                          type="button"
                        >
                          Cancel
                        </button>
                      )}
                    </div>
                  </form>
                )}
              </article>
            </section>

            <section className="mt-6 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
              <div>
                <h2 className="text-lg font-semibold">Monthly income schedules</h2>
                <p className="mt-1 text-sm text-slate-500">
                  Schedules add one dated income record for each due month. Stopping a schedule preserves past income.
                </p>
              </div>
              {overview.recurringSchedules.length === 0 ? (
                <p className="mt-5 rounded-xl bg-slate-50 p-5 text-sm text-slate-500">
                  No recurring income schedules yet.
                </p>
              ) : (
                <div className="mt-5 overflow-x-auto">
                  <table className="w-full min-w-[600px] text-left text-sm">
                    <thead className="border-b border-slate-200 text-xs uppercase tracking-wide text-slate-500">
                      <tr>
                        <th className="py-3 pr-4 font-medium">Schedule</th>
                        <th className="py-3 pr-4 font-medium">Source</th>
                        <th className="py-3 pr-4 font-medium">Dates</th>
                        <th className="py-3 pr-4 text-right font-medium">Monthly amount</th>
                        <th className="py-3 font-medium">Actions</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {overview.recurringSchedules.map((schedule) => (
                        <tr key={schedule.id}>
                          <td className="py-3 pr-4 font-medium">
                            {schedule.description}
                            <span className={`ml-2 rounded-full px-2 py-1 text-xs ${schedule.active ? 'bg-mint text-forest' : 'bg-slate-100 text-slate-500'}`}>
                              {schedule.active ? 'Active' : 'Stopped'}
                            </span>
                          </td>
                          <td className="py-3 pr-4 text-slate-600">{schedule.sourceName}</td>
                          <td className="py-3 pr-4 text-slate-500">
                            {schedule.startDate} – {schedule.endDate ?? 'No end date'}
                          </td>
                          <td className="py-3 pr-4 text-right font-medium">
                            {formatMoney(schedule.amount, schedule.currencyCode)}
                          </td>
                          <td className="py-3">
                            {schedule.active ? (
                              <div className="flex gap-3">
                                <button className="text-xs font-medium text-forest hover:underline" onClick={() => editRecurring(schedule)}>
                                  Edit
                                </button>
                                <button
                                  className="text-xs font-medium text-red-700 hover:underline"
                                  disabled={pendingDelete === `recurring:${schedule.id}`}
                                  onClick={() => void deleteItem('recurring', schedule.id, schedule.description)}
                                >
                                  Stop
                                </button>
                              </div>
                            ) : <span className="text-xs text-slate-400">—</span>}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          </>
        )}
      </div>
    </main>
  );
}

interface IncomeFieldsProps {
  amount: string;
  description: string;
  onAmount: (value: string) => void;
  onDescription: (value: string) => void;
  onSource: (value: IncomeSourceCode | '') => void;
  source: IncomeSourceCode | '';
  sources: IncomeSource[];
}

function IncomeFields({
  amount,
  description,
  onAmount,
  onDescription,
  onSource,
  source,
  sources,
}: IncomeFieldsProps) {
  return (
    <>
      <div>
        <label className="mb-2 block text-sm font-medium" htmlFor="income-source">Income source</label>
        <select
          className="input-field"
          id="income-source"
          onChange={(event) => onSource(event.target.value as IncomeSourceCode | '')}
          required
          value={source}
        >
          <option value="">Choose a source</option>
          {sources.map((option) => (
            <option key={option.code} value={option.code}>{option.name}</option>
          ))}
        </select>
      </div>
      <div>
        <label className="mb-2 block text-sm font-medium" htmlFor="income-description">Description</label>
        <input
          className="input-field"
          id="income-description"
          maxLength={120}
          onChange={(event) => onDescription(event.target.value)}
          required
          value={description}
        />
      </div>
      <div>
        <label className="mb-2 block text-sm font-medium" htmlFor="income-amount">Amount</label>
        <input
          className="input-field"
          id="income-amount"
          min="0.01"
          onChange={(event) => onAmount(event.target.value)}
          required
          step="0.01"
          type="number"
          value={amount}
        />
      </div>
    </>
  );
}
