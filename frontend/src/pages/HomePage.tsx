import { useCallback, useEffect, useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { isUserIdentity, useAuth, UserIdentity } from '../auth/AuthContext';

type ProfileState =
  | { status: 'loading' }
  | { status: 'ready'; user: UserIdentity }
  | { status: 'error'; message: string };

async function responseError(response: Response) {
  try {
    const payload: unknown = await response.json();
    if (typeof payload === 'object' && payload !== null) {
      const message = (payload as Record<string, unknown>).message;
      if (typeof message === 'string') {
        return message;
      }
    }
  } catch {
    return `Request failed (${response.status})`;
  }
  return `Request failed (${response.status})`;
}

export default function HomePage() {
  const { authenticatedFetch, logout, status } = useAuth();
  const [profile, setProfile] = useState<ProfileState>({ status: 'loading' });
  const [logoutError, setLogoutError] = useState<string | null>(null);
  const [signingOut, setSigningOut] = useState(false);

  const loadProfile = useCallback(async () => {
    setProfile({ status: 'loading' });
    try {
      const response = await authenticatedFetch('/auth/me');
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      const user: unknown = await response.json();
      if (!isUserIdentity(user)) {
        throw new Error('The server returned an invalid profile response');
      }
      setProfile({ status: 'ready', user });
    } catch (error) {
      setProfile({
        status: 'error',
        message: error instanceof Error ? error.message : 'Unable to load your profile',
      });
    }
  }, [authenticatedFetch]);

  useEffect(() => {
    void loadProfile();
  }, [loadProfile]);

  async function handleLogout() {
    setLogoutError(null);
    setSigningOut(true);
    try {
      await logout();
    } catch (error) {
      setLogoutError(error instanceof Error ? error.message : 'Unable to sign out');
    } finally {
      setSigningOut(false);
    }
  }

  if (status !== 'authenticated') {
    return <Navigate to="/login" replace />;
  }

  return (
    <main className="min-h-screen bg-slate-50 px-5 py-6 text-ink sm:px-10 sm:py-10">
      <div className="mx-auto flex min-h-[80vh] max-w-5xl flex-col">
        <header className="flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <span aria-hidden="true" className="grid h-10 w-10 place-items-center rounded-xl bg-forest text-lg font-bold text-white">
              F
            </span>
            <span className="text-lg font-semibold tracking-tight">FinPilot AI</span>
          </div>
          <div className="flex items-center gap-2">
            <Link className="button-secondary" to="/income">Income</Link>
            <Link className="button-secondary" to="/expenses">Expenses</Link>
            <Link className="button-secondary" to="/budgets">Budgets</Link>
            <Link className="button-secondary" to="/settings">Account settings</Link>
            <button className="button-secondary" disabled={signingOut} onClick={() => void handleLogout()}>
              {signingOut ? 'Signing out...' : 'Sign out'}
            </button>
          </div>
        </header>

        <section className="my-auto py-16">
          <p className="mb-4 text-sm font-semibold uppercase tracking-[0.18em] text-forest">
            Personal finance workspace
          </p>
          <h1 className="text-4xl font-semibold tracking-tight sm:text-5xl">
            You’re signed in.
          </h1>
          {profile.status === 'loading' && (
            <p className="mt-5 text-slate-600" role="status">Loading your profile...</p>
          )}
          {profile.status === 'error' && (
            <div className="mt-5">
              <p className="text-sm text-red-700" role="alert">{profile.message}</p>
              <button className="button-secondary mt-3" onClick={() => void loadProfile()}>
                Retry
              </button>
            </div>
          )}
          {profile.status === 'ready' && (
            <div className="mt-8 grid gap-4 sm:grid-cols-2">
              <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                <p className="text-sm text-slate-500">Signed in as</p>
                <p className="mt-1 break-all text-lg font-medium">{profile.user.email}</p>
                <p className="mt-3 text-sm text-slate-500">
                  Role{profile.user.roles.length === 1 ? '' : 's'}: {profile.user.roles.join(', ') || 'None'}
                </p>
              </div>
              <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                <p className="text-sm font-medium">Financial profile</p>
                <p className="mt-2 text-sm leading-6 text-slate-600">
                  Add your goals and preferences to build a financial profile tailored to you.
                </p>
                <Link className="button-primary mt-4" to="/onboarding">Set up your profile</Link>
              </div>
            </div>
          )}
          {logoutError && <p className="mt-4 text-sm text-red-700" role="alert">{logoutError}</p>}
        </section>

        <footer className="border-t border-slate-200 pt-5 text-sm text-slate-500">
          Built for a more confident financial future.
        </footer>
      </div>
    </main>
  );
}
