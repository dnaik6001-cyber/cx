import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import AuthPageLayout from '../components/AuthPageLayout';
import { apiFetch, responseError } from '../auth/api';

type VerificationState = 'loading' | 'success' | 'error';

export default function VerifyEmailPage() {
  const [state, setState] = useState<VerificationState>('loading');
  const [message, setMessage] = useState('Verifying your email...');
  const started = useRef(false);
  const token = useRef(new URLSearchParams(window.location.search).get('token') ?? '');

  useEffect(() => {
    if (started.current) {
      return;
    }
    started.current = true;
    window.history.replaceState({}, '', '/verify-email');

    if (!token.current) {
      setState('error');
      setMessage('This verification link is missing its token.');
      return;
    }

    void apiFetch('/auth/verify-email', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ token: token.current }),
    }).then(async (response) => {
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      setState('success');
      setMessage('Your email is verified. You can now sign in.');
    }).catch((error: unknown) => {
      setState('error');
      setMessage(error instanceof Error ? error.message : 'Unable to verify this email');
    });
  }, []);

  return (
    <AuthPageLayout
      eyebrow="Email verification"
      title="Confirm your email."
      description="Email verification links can only be used once and expire after 24 hours."
    >
      <h2 className="text-xl font-semibold">Verification status</h2>
      <p className={`mt-5 text-sm leading-6 ${state === 'error' ? 'text-red-700' : 'text-slate-600'}`} role={state === 'loading' ? 'status' : 'alert'}>
        {message}
      </p>
      {state !== 'loading' && (
        <Link className="button-primary mt-6 w-full" to="/login">Continue to sign in</Link>
      )}
    </AuthPageLayout>
  );
}
