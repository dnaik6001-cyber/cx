import { FormEvent, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import AuthPageLayout from '../components/AuthPageLayout';
import { apiFetch, responseError } from '../auth/api';

export default function ResetPasswordPage() {
  const [token] = useState(() => new URLSearchParams(window.location.search).get('token') ?? '');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (window.location.search) {
      window.history.replaceState({}, '', '/reset-password');
    }
  }, []);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setMessage(null);
    if (!token) {
      setError('This password reset link is missing its token.');
      return;
    }
    if (password !== confirmation) {
      setError('The passwords do not match.');
      return;
    }

    setSubmitting(true);
    try {
      const response = await apiFetch('/auth/reset-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ token, newPassword: password }),
      });
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      setMessage('Your password has been reset. Sign in with your new password.');
    } catch (submitError) {
      setError(submitError instanceof Error ? submitError.message : 'Unable to reset password');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthPageLayout
      eyebrow="Account recovery"
      title="Choose a new password."
      description="Reset links expire after one hour and can only be used once."
    >
      <h2 className="text-xl font-semibold">Reset password</h2>
      {message ? (
        <p className="mt-5 rounded-xl bg-mint p-4 text-sm leading-6 text-forest" role="status">{message}</p>
      ) : (
        <form className="mt-7 space-y-5" onSubmit={handleSubmit}>
          <div>
            <label className="mb-2 block text-sm font-medium" htmlFor="new-password">New password</label>
            <input
              autoComplete="new-password"
              className="input-field"
              id="new-password"
              maxLength={72}
              minLength={12}
              onChange={(event) => setPassword(event.target.value)}
              required
              type="password"
              value={password}
            />
          </div>
          <div>
            <label className="mb-2 block text-sm font-medium" htmlFor="confirm-password">Confirm password</label>
            <input
              autoComplete="new-password"
              className="input-field"
              id="confirm-password"
              maxLength={72}
              minLength={12}
              onChange={(event) => setConfirmation(event.target.value)}
              required
              type="password"
              value={confirmation}
            />
          </div>
          {error && <p className="text-sm text-red-700" role="alert">{error}</p>}
          <button className="button-primary w-full" disabled={submitting} type="submit">
            {submitting ? 'Resetting...' : 'Reset password'}
          </button>
        </form>
      )}
      <p className="mt-6 text-sm text-slate-600">
        <Link className="font-medium text-forest hover:underline" to="/login">Back to sign in</Link>
      </p>
    </AuthPageLayout>
  );
}
