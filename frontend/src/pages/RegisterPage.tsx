import { FormEvent, useState } from 'react';
import { Link } from 'react-router-dom';
import AuthPageLayout from '../components/AuthPageLayout';
import { apiFetch, responseError } from '../auth/api';

export default function RegisterPage() {
  const [displayName, setDisplayName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setMessage(null);
    setSubmitting(true);
    try {
      const response = await apiFetch('/auth/register', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ displayName, email, password }),
      });
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      setMessage('If the account is eligible, verification instructions will be sent by email.');
    } catch (submitError) {
      setError(submitError instanceof Error ? submitError.message : 'Unable to register');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthPageLayout
      eyebrow="Get started"
      title="Create your account."
      description="Set up your secure FinPilot account. You’ll verify your email before signing in."
    >
      <h2 className="text-xl font-semibold">Create account</h2>
      <form className="mt-7 space-y-5" onSubmit={handleSubmit}>
        <div>
          <label className="mb-2 block text-sm font-medium" htmlFor="display-name">Name</label>
          <input
            autoComplete="name"
            className="input-field"
            id="display-name"
            maxLength={100}
            onChange={(event) => setDisplayName(event.target.value)}
            required
            value={displayName}
          />
        </div>
        <div>
          <label className="mb-2 block text-sm font-medium" htmlFor="register-email">Email</label>
          <input
            autoComplete="email"
            className="input-field"
            id="register-email"
            maxLength={320}
            onChange={(event) => setEmail(event.target.value)}
            required
            type="email"
            value={email}
          />
        </div>
        <div>
          <label className="mb-2 block text-sm font-medium" htmlFor="register-password">Password</label>
          <input
            autoComplete="new-password"
            className="input-field"
            id="register-password"
            maxLength={72}
            minLength={12}
            onChange={(event) => setPassword(event.target.value)}
            required
            type="password"
            value={password}
          />
          <p className="mt-2 text-xs text-slate-500">Use at least 12 characters.</p>
        </div>
        {message && <p className="text-sm text-forest" role="status">{message}</p>}
        {error && <p className="text-sm text-red-700" role="alert">{error}</p>}
        <button className="button-primary w-full" disabled={submitting} type="submit">
          {submitting ? 'Creating account...' : 'Create account'}
        </button>
      </form>
      <p className="mt-6 text-sm text-slate-600">
        Already registered? <Link className="font-medium text-forest hover:underline" to="/login">Sign in</Link>
      </p>
    </AuthPageLayout>
  );
}
