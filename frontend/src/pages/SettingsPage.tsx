import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { responseError } from '../auth/api';
import { useAuth } from '../auth/AuthContext';

interface Profile {
  userId: string;
  email: string;
  emailVerified: boolean;
  displayName: string;
  timezone: string;
  locale: string;
  emailNotificationsEnabled: boolean;
}

type ProfileState =
  | { status: 'loading' }
  | { status: 'ready'; profile: Profile }
  | { status: 'error'; message: string };

function isProfile(value: unknown): value is Profile {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const profile = value as Record<string, unknown>;
  return typeof profile.userId === 'string'
    && typeof profile.email === 'string'
    && typeof profile.emailVerified === 'boolean'
    && typeof profile.displayName === 'string'
    && typeof profile.timezone === 'string'
    && typeof profile.locale === 'string'
    && typeof profile.emailNotificationsEnabled === 'boolean';
}

export default function SettingsPage() {
  const { authenticatedFetch, clearSession, status } = useAuth();
  const [profileState, setProfileState] = useState<ProfileState>({ status: 'loading' });
  const [profileMessage, setProfileMessage] = useState<string | null>(null);
  const [profileError, setProfileError] = useState<string | null>(null);
  const [savingProfile, setSavingProfile] = useState(false);
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [passwordError, setPasswordError] = useState<string | null>(null);
  const [changingPassword, setChangingPassword] = useState(false);

  const loadProfile = useCallback(async () => {
    setProfileState({ status: 'loading' });
    try {
      const response = await authenticatedFetch('/account/profile');
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      const data: unknown = await response.json();
      if (!isProfile(data)) {
        throw new Error('The server returned an invalid profile response');
      }
      setProfileState({ status: 'ready', profile: data });
    } catch (error) {
      setProfileState({
        status: 'error',
        message: error instanceof Error ? error.message : 'Unable to load account settings',
      });
    }
  }, [authenticatedFetch]);

  useEffect(() => {
    void loadProfile();
  }, [loadProfile]);

  async function saveProfile(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (profileState.status !== 'ready') {
      return;
    }
    setProfileError(null);
    setProfileMessage(null);
    setSavingProfile(true);
    try {
      const { displayName, timezone, locale, emailNotificationsEnabled } = profileState.profile;
      const response = await authenticatedFetch('/account/profile', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ displayName, timezone, locale, emailNotificationsEnabled }),
      });
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      const data: unknown = await response.json();
      if (!isProfile(data)) {
        throw new Error('The server returned an invalid profile response');
      }
      setProfileState({ status: 'ready', profile: data });
      setProfileMessage('Account settings saved.');
    } catch (error) {
      setProfileError(error instanceof Error ? error.message : 'Unable to save account settings');
    } finally {
      setSavingProfile(false);
    }
  }

  async function changePassword(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPasswordError(null);
    if (newPassword !== confirmPassword) {
      setPasswordError('The passwords do not match.');
      return;
    }
    setChangingPassword(true);
    try {
      const response = await authenticatedFetch('/auth/change-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ currentPassword, newPassword }),
      });
      if (!response.ok) {
        throw new Error(await responseError(response));
      }
      clearSession();
    } catch (error) {
      setPasswordError(error instanceof Error ? error.message : 'Unable to change password');
    } finally {
      setChangingPassword(false);
    }
  }

  if (status !== 'authenticated') {
    return <Navigate to="/login" replace />;
  }

  return (
    <main className="min-h-screen bg-slate-50 px-5 py-6 text-ink sm:px-10 sm:py-10">
      <div className="mx-auto max-w-3xl">
        <header className="flex items-center justify-between">
          <div>
            <p className="text-sm font-semibold uppercase tracking-[0.18em] text-forest">FinPilot AI</p>
            <h1 className="mt-2 text-3xl font-semibold tracking-tight">Account settings</h1>
          </div>
          <Link className="button-secondary" to="/">Back</Link>
        </header>

        <section className="mt-8 rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
          <h2 className="text-xl font-semibold">Profile and preferences</h2>
          {profileState.status === 'loading' && (
            <p className="mt-5 text-slate-600" role="status">Loading settings...</p>
          )}
          {profileState.status === 'error' && (
            <div className="mt-5">
              <p className="text-sm text-red-700" role="alert">{profileState.message}</p>
              <button className="button-secondary mt-3" onClick={() => void loadProfile()}>Retry</button>
            </div>
          )}
          {profileState.status === 'ready' && (
            <>
              <p className="mt-2 break-all text-sm text-slate-500">
                {profileState.profile.email} · {profileState.profile.emailVerified ? 'Verified' : 'Unverified'}
              </p>
              <form className="mt-6 space-y-5" onSubmit={saveProfile}>
                <div>
                  <label className="mb-2 block text-sm font-medium" htmlFor="settings-name">Display name</label>
                  <input
                    className="input-field"
                    id="settings-name"
                    maxLength={100}
                    onChange={(event) => setProfileState({
                      status: 'ready',
                      profile: { ...profileState.profile, displayName: event.target.value },
                    })}
                    required
                    value={profileState.profile.displayName}
                  />
                </div>
                <div className="grid gap-5 sm:grid-cols-2">
                  <div>
                    <label className="mb-2 block text-sm font-medium" htmlFor="settings-timezone">Time zone</label>
                    <input
                      className="input-field"
                      id="settings-timezone"
                      maxLength={64}
                      onChange={(event) => setProfileState({
                        status: 'ready',
                        profile: { ...profileState.profile, timezone: event.target.value },
                      })}
                      required
                      value={profileState.profile.timezone}
                    />
                  </div>
                  <div>
                    <label className="mb-2 block text-sm font-medium" htmlFor="settings-locale">Locale</label>
                    <input
                      className="input-field"
                      id="settings-locale"
                      maxLength={20}
                      onChange={(event) => setProfileState({
                        status: 'ready',
                        profile: { ...profileState.profile, locale: event.target.value },
                      })}
                      required
                      value={profileState.profile.locale}
                    />
                  </div>
                </div>
                <label className="flex items-center gap-3 text-sm text-slate-700">
                  <input
                    checked={profileState.profile.emailNotificationsEnabled}
                    onChange={(event) => setProfileState({
                      status: 'ready',
                      profile: {
                        ...profileState.profile,
                        emailNotificationsEnabled: event.target.checked,
                      },
                    })}
                    type="checkbox"
                  />
                  Allow account emails and notifications
                </label>
                {profileError && <p className="text-sm text-red-700" role="alert">{profileError}</p>}
                {profileMessage && <p className="text-sm text-forest" role="status">{profileMessage}</p>}
                <button className="button-primary" disabled={savingProfile} type="submit">
                  {savingProfile ? 'Saving...' : 'Save settings'}
                </button>
              </form>
            </>
          )}
        </section>

        <section className="mt-6 rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
          <h2 className="text-xl font-semibold">Change password</h2>
          <p className="mt-2 text-sm text-slate-500">Changing your password signs out all active sessions.</p>
          <form className="mt-6 space-y-5" onSubmit={changePassword}>
            <div>
              <label className="mb-2 block text-sm font-medium" htmlFor="current-password">Current password</label>
              <input
                autoComplete="current-password"
                className="input-field"
                id="current-password"
                maxLength={72}
                onChange={(event) => setCurrentPassword(event.target.value)}
                required
                type="password"
                value={currentPassword}
              />
            </div>
            <div>
              <label className="mb-2 block text-sm font-medium" htmlFor="settings-new-password">New password</label>
              <input
                autoComplete="new-password"
                className="input-field"
                id="settings-new-password"
                maxLength={72}
                minLength={12}
                onChange={(event) => setNewPassword(event.target.value)}
                required
                type="password"
                value={newPassword}
              />
            </div>
            <div>
              <label className="mb-2 block text-sm font-medium" htmlFor="settings-confirm-password">Confirm new password</label>
              <input
                autoComplete="new-password"
                className="input-field"
                id="settings-confirm-password"
                maxLength={72}
                minLength={12}
                onChange={(event) => setConfirmPassword(event.target.value)}
                required
                type="password"
                value={confirmPassword}
              />
            </div>
            {passwordError && <p className="text-sm text-red-700" role="alert">{passwordError}</p>}
            <button className="button-primary" disabled={changingPassword} type="submit">
              {changingPassword ? 'Changing password...' : 'Change password'}
            </button>
          </form>
        </section>
      </div>
    </main>
  );
}
