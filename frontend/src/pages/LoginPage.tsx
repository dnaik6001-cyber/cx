import { FormEvent, useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

export default function LoginPage() {
  const { status, login } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (status === 'authenticated') {
    return <Navigate to="/" replace />;
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(email, password);
    } catch (submitError) {
      setError(submitError instanceof Error ? submitError.message : 'Unable to sign in');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="min-h-screen bg-slate-50 px-5 py-8 text-ink sm:px-10">
      <div className="mx-auto flex min-h-[85vh] max-w-6xl flex-col">
        <header className="flex items-center gap-3">
          <span aria-hidden="true" className="grid h-10 w-10 place-items-center rounded-xl bg-forest text-lg font-bold text-white">
            F
          </span>
          <span className="text-lg font-semibold tracking-tight">FinPilot AI</span>
        </header>

        <div className="my-auto grid items-center gap-12 py-16 md:grid-cols-2 md:gap-20">
          <section className="max-w-lg">
            <p className="mb-4 text-sm font-semibold uppercase tracking-[0.18em] text-forest">
              Your finances, in focus
            </p>
            <h1 className="text-4xl font-semibold tracking-tight sm:text-5xl">
              Welcome back.
            </h1>
            <p className="mt-5 text-base leading-7 text-slate-600">
              Sign in to continue to your personal finance workspace.
            </p>
          </section>

          <section className="w-full max-w-md rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-9">
            <h2 className="text-xl font-semibold">Sign in</h2>
            <p className="mt-2 text-sm text-slate-500">Use your FinPilot account details.</p>
            <form className="mt-7 space-y-5" onSubmit={handleSubmit}>
              <div>
                <label className="mb-2 block text-sm font-medium" htmlFor="email">Email</label>
                <input
                  autoComplete="email"
                  className="input-field"
                  id="email"
                  maxLength={320}
                  onChange={(event) => setEmail(event.target.value)}
                  required
                  type="email"
                  value={email}
                />
              </div>
              <div>
                <label className="mb-2 block text-sm font-medium" htmlFor="password">Password</label>
                <input
                  autoComplete="current-password"
                  className="input-field"
                  id="password"
                  maxLength={72}
                  onChange={(event) => setPassword(event.target.value)}
                  required
                  type="password"
                  value={password}
                />
              </div>
              {error && <p className="text-sm text-red-700" role="alert">{error}</p>}
              <button className="button-primary w-full" disabled={submitting} type="submit">
                {submitting ? 'Signing in...' : 'Sign in'}
              </button>
            </form>
            <div className="mt-5 flex flex-col gap-2 text-sm">
              <Link className="font-medium text-forest hover:underline" to="/forgot-password">
                Forgot your password?
              </Link>
              <Link className="font-medium text-forest hover:underline" to="/resend-verification">
                Resend email verification
              </Link>
              <p className="text-slate-600">
                New to FinPilot? <Link className="font-medium text-forest hover:underline" to="/register">Create an account</Link>
              </p>
            </div>
          </section>
        </div>

        <footer className="border-t border-slate-200 pt-5 text-sm text-slate-500">
          Built for a more confident financial future.
        </footer>
      </div>
    </main>
  );
}
