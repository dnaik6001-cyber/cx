import { FormEvent, useState } from 'react';
import { Link } from 'react-router-dom';
import AuthPageLayout from '../components/AuthPageLayout';
import { apiFetch, responseError } from '../auth/api';

interface EmailActionPageProps {
  title: string;
  description: string;
  endpoint: '/auth/forgot-password' | '/auth/resend-verification';
  submitLabel: string;
  successMessage: string;
}

export default function EmailActionPage({
  title,
  description,
  endpoint,
  submitLabel,
  successMessage,
}: EmailActionPageProps) {
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const response = await apiFetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email }),
      });
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      setSent(true);
    } catch (submitError) {
      setError(submitError instanceof Error ? submitError.message : 'Unable to send email');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthPageLayout eyebrow="Account help" title={title} description={description}>
      <h2 className="text-xl font-semibold">{submitLabel}</h2>
      {sent ? (
        <p className="mt-5 rounded-xl bg-mint p-4 text-sm leading-6 text-forest" role="status">
          {successMessage}
        </p>
      ) : (
        <form className="mt-7 space-y-5" onSubmit={handleSubmit}>
          <div>
            <label className="mb-2 block text-sm font-medium" htmlFor="action-email">Email</label>
            <input
              autoComplete="email"
              className="input-field"
              id="action-email"
              maxLength={320}
              onChange={(event) => setEmail(event.target.value)}
              required
              type="email"
              value={email}
            />
          </div>
          {error && <p className="text-sm text-red-700" role="alert">{error}</p>}
          <button className="button-primary w-full" disabled={submitting} type="submit">
            {submitting ? 'Sending...' : submitLabel}
          </button>
        </form>
      )}
      <p className="mt-6 text-sm text-slate-600">
        <Link className="font-medium text-forest hover:underline" to="/login">Back to sign in</Link>
      </p>
    </AuthPageLayout>
  );
}
