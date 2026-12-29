import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { responseError } from '../auth/api';
import { useAuth } from '../auth/AuthContext';
import {
  emptyOnboardingForm,
  isOnboardingData,
  OnboardingData,
  OnboardingFormValues,
  onboardingFormFromData,
} from '../onboarding/types';

const steps = ['Personal details', 'Work and family', 'Experience and risk', 'Preferences'];

type PageState =
  | { status: 'loading' }
  | { status: 'ready'; result: OnboardingData | null }
  | { status: 'error'; message: string };

export default function OnboardingPage() {
  const { authenticatedFetch, status } = useAuth();
  const [page, setPage] = useState<PageState>({ status: 'loading' });
  const [values, setValues] = useState<OnboardingFormValues>(emptyOnboardingForm);
  const [step, setStep] = useState(0);
  const [fieldError, setFieldError] = useState<string | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const loadOnboarding = useCallback(async () => {
    setPage({ status: 'loading' });
    try {
      const response = await authenticatedFetch('/onboarding');
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      const data: unknown = await response.json();
      if (!isOnboardingData(data)) {
        throw new Error('The server returned an invalid onboarding response');
      }
      setPage({ status: 'ready', result: data.completed ? data : null });
      setValues(data.completed ? onboardingFormFromData(data) : emptyOnboardingForm());
    } catch (error) {
      setPage({
        status: 'error',
        message: error instanceof Error ? error.message : 'Unable to load onboarding',
      });
    }
  }, [authenticatedFetch]);

  useEffect(() => {
    if (status === 'authenticated') {
      void loadOnboarding();
    }
  }, [loadOnboarding, status]);

  function update<K extends keyof OnboardingFormValues>(key: K, value: OnboardingFormValues[K]) {
    setValues((current) => ({ ...current, [key]: value }));
    setFieldError(null);
  }

  function validateCurrentStep() {
    if (step === 0) {
      if (!/^[a-z]{2}$/i.test(values.countryCode.trim())) {
        return 'Enter a valid two-letter country code, such as IN or US.';
      }
      if (!/^[a-z]{3}$/i.test(values.currencyCode.trim())) {
        return 'Enter a valid three-letter currency code, such as INR or USD.';
      }
      if (values.monthlyIncome.trim() === ''
        || !Number.isFinite(Number(values.monthlyIncome))
        || Number(values.monthlyIncome) < 0) {
        return 'Enter a valid monthly income of zero or more.';
      }
    }
    if (step === 1) {
      if (!values.employmentStatus) {
        return 'Select your employment status.';
      }
      const dependents = Number(values.dependentsCount);
      if (!Number.isInteger(dependents) || dependents < 0 || dependents > 20) {
        return 'Enter a whole number of dependents from 0 to 20.';
      }
    }
    if (step === 2 && (!values.experienceLevel || !values.riskTolerance)) {
      return 'Select your financial experience and risk tolerance.';
    }
    if (step === 3 && !values.primaryGoal) {
      return 'Select a primary financial goal.';
    }
    return null;
  }

  function advanceStep() {
    const error = validateCurrentStep();
    if (error) {
      setFieldError(error);
      return;
    }
    setFieldError(null);
    setStep((current) => Math.min(current + 1, steps.length - 1));
  }

  async function submitOnboarding(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const error = validateCurrentStep();
    if (error) {
      setFieldError(error);
      return;
    }
    if (!values.employmentStatus || !values.experienceLevel || !values.riskTolerance || !values.primaryGoal) {
      setSubmitError('Complete all required onboarding steps before saving.');
      return;
    }

    setSubmitError(null);
    setSubmitting(true);
    try {
      const response = await authenticatedFetch('/onboarding', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          ...values,
          countryCode: values.countryCode.trim().toUpperCase(),
          currencyCode: values.currencyCode.trim().toUpperCase(),
          monthlyIncome: values.monthlyIncome,
          dependentsCount: Number(values.dependentsCount),
          industry: values.industry.trim() || null,
        }),
      });
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      const data: unknown = await response.json();
      if (!isOnboardingData(data) || !data.completed) {
        throw new Error('The server did not save your onboarding profile');
      }
      setPage({ status: 'ready', result: data });
    } catch (error) {
      setSubmitError(error instanceof Error ? error.message : 'Unable to save onboarding');
    } finally {
      setSubmitting(false);
    }
  }

  if (status !== 'authenticated') {
    return <Navigate to="/login" replace />;
  }

  return (
    <main className="min-h-screen bg-slate-50 px-5 py-6 text-ink sm:px-10 sm:py-10">
      <div className="mx-auto max-w-3xl">
        <header className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <p className="text-sm font-semibold uppercase tracking-[0.18em] text-forest">FinPilot AI</p>
            <h1 className="mt-2 text-3xl font-semibold tracking-tight">Your financial profile</h1>
          </div>
          <Link className="button-secondary" to="/">Back to dashboard</Link>
        </header>

        {page.status === 'loading' && (
          <p className="mt-10 text-slate-600" role="status">Loading your financial profile...</p>
        )}
        {page.status === 'error' && (
          <section className="mt-8 rounded-3xl border border-slate-200 bg-white p-6">
            <p className="text-sm text-red-700" role="alert">{page.message}</p>
            <button className="button-secondary mt-4" onClick={() => void loadOnboarding()}>Try again</button>
          </section>
        )}
        {page.status === 'ready' && page.result && (
          <section className="mt-8 rounded-3xl border border-mint bg-white p-6 shadow-sm sm:p-8">
            <p className="text-sm font-semibold uppercase tracking-[0.14em] text-forest">Profile saved</p>
            <h2 className="mt-2 text-2xl font-semibold">
              {page.result.riskCategory?.toLowerCase()} risk profile
            </h2>
            <p className="mt-3 text-slate-600">
              Risk score {page.result.riskScore}/100 · Financial experience {page.result.experienceCategory?.toLowerCase()}
            </p>
            <Link className="button-primary mt-6" to="/">Continue to dashboard</Link>
            <button
              className="button-secondary ml-3 mt-6"
              onClick={() => setPage({ status: 'ready', result: null })}
            >
              Edit profile
            </button>
          </section>
        )}
        {page.status === 'ready' && !page.result && (
          <section className="mt-8 rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
            <div aria-label={`Step ${step + 1} of ${steps.length}`} className="mb-8">
              <div className="flex items-center justify-between gap-2">
                {steps.map((label, index) => (
                  <div className="flex flex-1 flex-col gap-2" key={label}>
                    <span className="hidden text-xs font-medium text-slate-500 sm:block">{label}</span>
                    <div className={`h-1.5 rounded-full ${index <= step ? 'bg-forest' : 'bg-slate-200'}`} />
                  </div>
                ))}
              </div>
              <p className="mt-3 text-sm text-slate-500">Step {step + 1} of {steps.length}: {steps[step]}</p>
            </div>

            <form noValidate onSubmit={submitOnboarding}>
              {step === 0 && (
                <fieldset className="space-y-5">
                  <legend className="text-xl font-semibold">A little about you</legend>
                  <p className="text-sm leading-6 text-slate-600">
                    Set your country, monthly income, and the currency you use. Income is used for your financial profile, not to increase your risk score.
                  </p>
                  <div className="grid gap-5 sm:grid-cols-2">
                    <div>
                      <label className="mb-2 block text-sm font-medium" htmlFor="country-code">Country code</label>
                      <input
                        autoComplete="country"
                        className="input-field"
                        id="country-code"
                        maxLength={2}
                        onChange={(event) => update('countryCode', event.target.value.toUpperCase())}
                        placeholder="IN"
                        required
                        value={values.countryCode}
                      />
                    </div>
                    <div>
                      <label className="mb-2 block text-sm font-medium" htmlFor="currency-code">
                        Currency code
                      </label>
                      <input
                        autoCapitalize="characters"
                        className="input-field"
                        id="currency-code"
                        maxLength={3}
                        onChange={(event) => update('currencyCode', event.target.value.toUpperCase())}
                        placeholder="INR"
                        required
                        value={values.currencyCode}
                      />
                      <p className="mt-2 text-xs text-slate-500">Use a three-letter ISO 4217 code.</p>
                    </div>
                  </div>
                  <div>
                    <label className="mb-2 block text-sm font-medium" htmlFor="monthly-income">
                      Monthly income
                    </label>
                    <input
                      className="input-field"
                      id="monthly-income"
                      min="0"
                      onChange={(event) => update('monthlyIncome', event.target.value)}
                      required
                      step="0.01"
                      type="number"
                      value={values.monthlyIncome}
                    />
                  </div>
                </fieldset>
              )}

              {step === 1 && (
                <fieldset className="space-y-5">
                  <legend className="text-xl font-semibold">Work and family</legend>
                  <p className="text-sm leading-6 text-slate-600">
                    These details help us understand income stability and financial responsibilities.
                  </p>
                  <div>
                    <label className="mb-2 block text-sm font-medium" htmlFor="employment-status">Employment status</label>
                    <select
                      className="input-field"
                      id="employment-status"
                      onChange={(event) => update('employmentStatus', event.target.value as OnboardingFormValues['employmentStatus'])}
                      required
                      value={values.employmentStatus}
                    >
                      <option value="">Choose status</option>
                      <option value="SALARIED">Salaried</option>
                      <option value="RETIRED">Retired</option>
                      <option value="SELF_EMPLOYED">Self-employed</option>
                      <option value="BUSINESS_OWNER">Business owner</option>
                      <option value="FREELANCE">Freelance</option>
                      <option value="CONTRACT">Contract</option>
                      <option value="UNEMPLOYED">Unemployed</option>
                      <option value="STUDENT">Student</option>
                    </select>
                  </div>
                  <div>
                    <label className="mb-2 block text-sm font-medium" htmlFor="industry">Industry (optional)</label>
                    <input
                      className="input-field"
                      id="industry"
                      maxLength={100}
                      onChange={(event) => update('industry', event.target.value)}
                      value={values.industry}
                    />
                  </div>
                  <div>
                    <label className="mb-2 block text-sm font-medium" htmlFor="dependents">
                      Number of dependents
                    </label>
                    <input
                      className="input-field"
                      id="dependents"
                      max="20"
                      min="0"
                      onChange={(event) => update('dependentsCount', event.target.value)}
                      required
                      step="1"
                      type="number"
                      value={values.dependentsCount}
                    />
                  </div>
                </fieldset>
              )}

              {step === 2 && (
                <fieldset className="space-y-5">
                  <legend className="text-xl font-semibold">Experience and risk</legend>
                  <p className="text-sm leading-6 text-slate-600">
                    There are no right answers. Your stated tolerance and experience are the largest factors in your profile.
                  </p>
                  <div>
                    <label className="mb-2 block text-sm font-medium" htmlFor="experience">Financial experience</label>
                    <select
                      className="input-field"
                      id="experience"
                      onChange={(event) => update('experienceLevel', event.target.value as OnboardingFormValues['experienceLevel'])}
                      required
                      value={values.experienceLevel}
                    >
                      <option value="">Choose experience</option>
                      <option value="BEGINNER">Beginner — new to managing or investing money</option>
                      <option value="INTERMEDIATE">Intermediate — some experience and familiarity</option>
                      <option value="ADVANCED">Advanced — experienced and confident</option>
                    </select>
                  </div>
                  <div>
                    <label className="mb-2 block text-sm font-medium" htmlFor="risk-tolerance">Risk tolerance</label>
                    <select
                      className="input-field"
                      id="risk-tolerance"
                      onChange={(event) => update('riskTolerance', event.target.value as OnboardingFormValues['riskTolerance'])}
                      required
                      value={values.riskTolerance}
                    >
                      <option value="">Choose risk tolerance</option>
                      <option value="LOW">Low — I prefer stability and smaller fluctuations</option>
                      <option value="MODERATE">Moderate — I can accept some ups and downs</option>
                      <option value="HIGH">High — I can accept larger fluctuations for potential growth</option>
                    </select>
                  </div>
                  <details className="rounded-xl bg-slate-50 p-4 text-sm text-slate-600">
                    <summary className="cursor-pointer font-medium text-ink">How your risk score is calculated</summary>
                    <ul className="mt-3 space-y-2 leading-5">
                      <li>Risk tolerance: 50% (low 0, moderate 50, high 100)</li>
                      <li>Financial experience: 20% (beginner 0, intermediate 50, advanced 100)</li>
                      <li>Employment stability: 15% (20–100 depending on employment status)</li>
                      <li>Dependents: 15% (0: 100, 1–2: 60, 3+: 20)</li>
                      <li>Overall bands: conservative 0–39, balanced 40–69, growth 70–100</li>
                    </ul>
                  </details>
                </fieldset>
              )}

              {step === 3 && (
                <fieldset className="space-y-5">
                  <legend className="text-xl font-semibold">Your preferences</legend>
                  <p className="text-sm leading-6 text-slate-600">
                    Choose what you would most like your financial plan to help with.
                  </p>
                  <div>
                    <label className="mb-2 block text-sm font-medium" htmlFor="primary-goal">Primary financial goal</label>
                    <select
                      className="input-field"
                      id="primary-goal"
                      onChange={(event) => update('primaryGoal', event.target.value as OnboardingFormValues['primaryGoal'])}
                      required
                      value={values.primaryGoal}
                    >
                      <option value="">Choose a goal</option>
                      <option value="SAVE">Build savings</option>
                      <option value="INVEST">Start or grow investments</option>
                      <option value="REDUCE_DEBT">Reduce debt</option>
                      <option value="BUY_HOME">Save for a home</option>
                      <option value="RETIREMENT">Plan for retirement</option>
                      <option value="OTHER">Another goal</option>
                    </select>
                  </div>
                  <label className="flex items-center gap-3 text-sm text-slate-700">
                    <input
                      checked={values.monthlySummaryEnabled}
                      onChange={(event) => update('monthlySummaryEnabled', event.target.checked)}
                      type="checkbox"
                    />
                    I’d like a monthly financial summary
                  </label>
                  <p className="rounded-xl bg-slate-50 p-4 text-sm leading-6 text-slate-600">
                    Your information is saved privately to your account. You can update this profile later.
                  </p>
                </fieldset>
              )}

              {fieldError && <p className="mt-5 text-sm text-red-700" role="alert">{fieldError}</p>}
              {submitError && <p className="mt-5 text-sm text-red-700" role="alert">{submitError}</p>}
              <div className="mt-8 flex flex-wrap justify-between gap-3">
                <button
                  className="button-secondary"
                  disabled={step === 0 || submitting}
                  onClick={() => {
                    setStep((current) => Math.max(current - 1, 0));
                    setFieldError(null);
                  }}
                  type="button"
                >
                  Back
                </button>
                {step < steps.length - 1 ? (
                  <button className="button-primary" onClick={advanceStep} type="button">
                    Continue
                  </button>
                ) : (
                  <button className="button-primary" disabled={submitting} type="submit">
                    {submitting ? 'Saving profile...' : 'Save financial profile'}
                  </button>
                )}
              </div>
            </form>
          </section>
        )}
      </div>
    </main>
  );
}
