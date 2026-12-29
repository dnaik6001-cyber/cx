import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Suspense } from 'react';
import { AuthProvider, useAuth } from './auth/AuthContext';
import EmailActionPage from './pages/EmailActionPage';
import HomePage from './pages/HomePage';
import LoginPage from './pages/LoginPage';
import OnboardingPage from './pages/OnboardingPage';
import RegisterPage from './pages/RegisterPage';
import ResetPasswordPage from './pages/ResetPasswordPage';
import SettingsPage from './pages/SettingsPage';
import VerifyEmailPage from './pages/VerifyEmailPage';
import IncomePage from './pages/IncomePage';
import ExpensePage from './pages/ExpensePage';
import BudgetPage from './pages/BudgetPage';

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { status, error, retrySession } = useAuth();

  if (status === 'checking') {
    return <main className="grid min-h-screen place-items-center text-slate-600">Checking your session...</main>;
  }

  if (status === 'error') {
    return (
      <main className="grid min-h-screen place-items-center px-5">
        <section className="max-w-md text-center">
          <p role="alert" className="text-slate-700">{error}</p>
          <button className="button-primary mt-5" onClick={() => void retrySession()}>
            Try again
          </button>
        </section>
      </main>
    );
  }

  if (status !== 'authenticated') {
    return <Navigate to="/login" replace />;
  }

  return children;
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route
            path="/forgot-password"
            element={
              <EmailActionPage
                title="Reset your password."
                description="Enter your account email. If it is eligible, we’ll send a secure reset link."
                endpoint="/auth/forgot-password"
                submitLabel="Send reset link"
                successMessage="If the account is eligible, password reset instructions will be sent by email."
              />
            }
          />
          <Route
            path="/resend-verification"
            element={
              <EmailActionPage
                title="Verify your email."
                description="We can send another verification link if your account still needs one."
                endpoint="/auth/resend-verification"
                submitLabel="Resend verification"
                successMessage="If the account needs verification, a new link will be sent by email."
              />
            }
          />
          <Route path="/verify-email" element={<VerifyEmailPage />} />
          <Route path="/reset-password" element={<ResetPasswordPage />} />
          <Route
            path="/income"
            element={
              <Suspense fallback={<main className="grid min-h-screen place-items-center text-slate-600">Loading income tools...</main>}>
                <ProtectedRoute>
                  <IncomePage />
                </ProtectedRoute>
              </Suspense>
            }
          />
          <Route
            path="/expenses"
            element={
              <Suspense fallback={<main className="grid min-h-screen place-items-center text-slate-600">Loading expense tools...</main>}>
                <ProtectedRoute>
                  <ExpensePage />
                </ProtectedRoute>
              </Suspense>
            }
          />
          <Route
            path="/budgets"
            element={
              <Suspense fallback={<main className="grid min-h-screen place-items-center text-slate-600">Loading budget tools...</main>}>
                <ProtectedRoute>
                  <BudgetPage />
                </ProtectedRoute>
              </Suspense>
            }
          />
          <Route
            path="/onboarding"
            element={
              <ProtectedRoute>
                <OnboardingPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/"
            element={
              <ProtectedRoute>
                <HomePage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/settings"
            element={
              <ProtectedRoute>
                <SettingsPage />
              </ProtectedRoute>
            }
          />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  );
}
