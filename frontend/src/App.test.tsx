import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from './App';

const testUser = {
  id: '67c2a63d-7737-407c-8830-44a2c28e07ad',
  email: 'local@example.test',
  roles: ['USER'],
};

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

function localDateString(date = new Date()) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

describe('authentication routes', () => {
  beforeEach(() => {
    window.history.replaceState({}, '', '/');
  });

  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
  });

  it('redirects unauthenticated users to the login form', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 401 })));

    render(<App />);

    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeTruthy();
    expect(screen.getByLabelText('Email')).toBeTruthy();
    expect(screen.getByLabelText('Password')).toBeTruthy();
  });

  it('signs in, loads the protected profile, and signs out', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(jsonResponse({
        accessToken: 'test-access-token',
        tokenType: 'Bearer',
        expiresIn: 900,
        user: testUser,
      }))
      .mockResolvedValueOnce(jsonResponse(testUser))
      .mockResolvedValueOnce(new Response(null, { status: 204 }));
    vi.stubGlobal('fetch', fetchMock);

    render(<App />);

    fireEvent.change(await screen.findByLabelText('Email'), {
      target: { value: testUser.email },
    });
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'local-test-password' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }));

    expect(await screen.findByText(testUser.email)).toBeTruthy();
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      'http://localhost:8080/api/v1/auth/login',
      expect.objectContaining({ method: 'POST', credentials: 'include' }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      3,
      'http://localhost:8080/api/v1/auth/me',
      expect.objectContaining({
        credentials: 'include',
        headers: expect.any(Headers),
      }),
    );

    fireEvent.click(screen.getByRole('button', { name: 'Sign out' }));
    await waitFor(() => expect(screen.getByRole('heading', { name: 'Sign in' })).toBeTruthy());
  });

  it('registers an account without revealing whether the email already exists', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response(null, { status: 202 }));
    vi.stubGlobal('fetch', fetchMock);
    window.history.replaceState({}, '', '/register');

    render(<App />);

    fireEvent.change(await screen.findByLabelText('Name'), {
      target: { value: 'Local Member' },
    });
    fireEvent.change(screen.getByLabelText('Email'), {
      target: { value: testUser.email },
    });
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'a-long-enough-password' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Create account' }));

    expect((await screen.findByRole('status')).textContent).toContain('verification instructions');
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      'http://localhost:8080/api/v1/auth/register',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({
          displayName: 'Local Member',
          email: testUser.email,
          password: 'a-long-enough-password',
        }),
      }),
    );
  });

  it('verifies an emailed token and removes it from the browser address', async () => {
    const fetchMock = vi.fn((url: string) => {
      if (url.endsWith('/auth/verify-email')) {
        return Promise.resolve(jsonResponse({ message: 'Email verified. You can sign in now.' }));
      }
      return Promise.resolve(new Response(null, { status: 401 }));
    });
    vi.stubGlobal('fetch', fetchMock);
    window.history.replaceState({}, '', '/verify-email?token=single-use-token');

    render(<App />);

    expect(await screen.findByText('Your email is verified. You can now sign in.')).toBeTruthy();
    expect(window.location.search).toBe('');
    expect(fetchMock).toHaveBeenCalledWith(
      'http://localhost:8080/api/v1/auth/verify-email',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ token: 'single-use-token' }),
      }),
    );
  });

  it('shows an identity-safe confirmation for password recovery requests', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response(null, { status: 202 }));
    vi.stubGlobal('fetch', fetchMock);
    window.history.replaceState({}, '', '/forgot-password');

    render(<App />);

    fireEvent.change(await screen.findByLabelText('Email'), {
      target: { value: testUser.email },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Send reset link' }));

    expect((await screen.findByRole('status')).textContent).toContain('If the account is eligible');
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      'http://localhost:8080/api/v1/auth/forgot-password',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ email: testUser.email }),
      }),
    );
  });

  it('completes the multi-step onboarding flow and preserves exact income precision', async () => {
    const savedProfile = {
      completed: true,
      countryCode: 'IN',
      monthlyIncome: '12345678901234567.89',
      currencyCode: 'INR',
      employmentStatus: 'SALARIED',
      industry: null,
      dependentsCount: 1,
      experienceLevel: 'ADVANCED',
      experienceScore: 100,
      experienceCategory: 'ADVANCED',
      riskTolerance: 'HIGH',
      toleranceScore: 100,
      employmentStabilityScore: 100,
      dependentsScore: 60,
      riskScore: 94,
      riskCategory: 'GROWTH',
      primaryGoal: 'SAVE',
      monthlySummaryEnabled: true,
    };
    const fetchMock = vi.fn((url: string, init?: RequestInit) => {
      if (url.endsWith('/auth/refresh')) {
        return Promise.resolve(jsonResponse({
          accessToken: 'test-access-token',
          tokenType: 'Bearer',
          expiresIn: 900,
          user: testUser,
        }));
      }
      if (url.endsWith('/onboarding') && init?.method === 'PUT') {
        return Promise.resolve(jsonResponse(savedProfile));
      }
      if (url.endsWith('/onboarding')) {
        return Promise.resolve(jsonResponse({
          completed: false,
          countryCode: null,
          monthlyIncome: null,
          currencyCode: null,
          employmentStatus: null,
          industry: null,
          dependentsCount: null,
          experienceLevel: null,
          experienceScore: 0,
          experienceCategory: null,
          riskTolerance: null,
          toleranceScore: 0,
          employmentStabilityScore: 0,
          dependentsScore: 0,
          riskScore: 0,
          riskCategory: null,
          primaryGoal: null,
          monthlySummaryEnabled: null,
        }));
      }
      return Promise.resolve(new Response(null, { status: 404 }));
    });
    vi.stubGlobal('fetch', fetchMock);
    window.history.replaceState({}, '', '/onboarding');

    render(<App />);

    fireEvent.change(await screen.findByLabelText('Country code'), {
      target: { value: 'IN' },
    });
    fireEvent.change(screen.getByLabelText('Currency code'), {
      target: { value: 'INR' },
    });
    fireEvent.change(screen.getByLabelText('Monthly income'), {
      target: { value: '12345678901234567.89' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Continue' }));

    fireEvent.change(screen.getByLabelText('Employment status'), {
      target: { value: 'SALARIED' },
    });
    fireEvent.change(screen.getByLabelText('Number of dependents'), {
      target: { value: '1' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Continue' }));

    fireEvent.change(screen.getByLabelText('Financial experience'), {
      target: { value: 'ADVANCED' },
    });
    fireEvent.change(screen.getByLabelText('Risk tolerance'), {
      target: { value: 'HIGH' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Continue' }));

    fireEvent.change(screen.getByLabelText('Primary financial goal'), {
      target: { value: 'SAVE' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Save financial profile' }));

    expect(await screen.findByText('growth risk profile')).toBeTruthy();
    const putCall = fetchMock.mock.calls.find(([url, init]) => (
      url.endsWith('/onboarding') && init?.method === 'PUT'
    ));
    expect(putCall).toBeTruthy();
    const requestBody = JSON.parse(putCall?.[1]?.body as string) as Record<string, unknown>;
    expect(requestBody.monthlyIncome).toBe('12345678901234567.89');
    expect(requestBody.dependentsCount).toBe(1);
  });

  it('adds a one-time income entry using the active account currency', async () => {
    const overview = {
      selectedMonth: new Date().toISOString().slice(0, 7),
      currencyCode: 'INR',
      selectedMonthTotal: '1234.50',
      sourceTotals: [
        { source: 'SALARY', sourceName: 'Salary', amount: '1234.50' },
        { source: 'FREELANCING', sourceName: 'Freelancing', amount: '0' },
        { source: 'BUSINESS', sourceName: 'Business', amount: '0' },
        { source: 'RENTAL', sourceName: 'Rental', amount: '0' },
        { source: 'INTEREST', sourceName: 'Interest', amount: '0' },
      ],
      monthlyTotals: [{ month: new Date().toISOString().slice(0, 7), amount: '1234.50' }],
      recentIncome: [],
      recurringSchedules: [],
    };
    const record = {
      id: 'd8832fd4-ff83-47f3-975b-b87fe909b345',
      source: 'SALARY',
      sourceName: 'Salary',
      description: 'Monthly salary',
      amount: '1234.50',
      currencyCode: 'INR',
      incomeDate: localDateString(),
      recurring: false,
    };
    const fetchMock = vi.fn((url: string, init?: RequestInit) => {
      if (url.endsWith('/auth/refresh')) {
        return Promise.resolve(jsonResponse({
          accessToken: 'income-preview-token',
          tokenType: 'Bearer',
          expiresIn: 900,
          user: testUser,
        }));
      }
      if (url.endsWith('/income/sources')) {
        return Promise.resolve(jsonResponse([
          { code: 'SALARY', name: 'Salary' },
          { code: 'FREELANCING', name: 'Freelancing' },
          { code: 'BUSINESS', name: 'Business' },
          { code: 'RENTAL', name: 'Rental' },
          { code: 'INTEREST', name: 'Interest' },
        ]));
      }
      if (url.includes('/income/history')) {
        return Promise.resolve(jsonResponse([]));
      }
      if (url.includes('/income/overview')) {
        return Promise.resolve(jsonResponse(overview));
      }
      if (url.endsWith('/income/one-time') && init?.method === 'POST') {
        return Promise.resolve(jsonResponse(record, 201));
      }
      return Promise.resolve(new Response(null, { status: 404 }));
    });
    vi.stubGlobal('fetch', fetchMock);
    window.history.replaceState({}, '', '/income');

    render(<App />);

    fireEvent.change(await screen.findByLabelText('Income source'), {
      target: { value: 'SALARY' },
    });
    fireEvent.change(screen.getByLabelText('Description'), {
      target: { value: 'Monthly salary' },
    });
    fireEvent.change(screen.getByLabelText('Amount'), {
      target: { value: '1234.50' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Add income' }));

    expect(await screen.findByText('Income entry added.')).toBeTruthy();
    const createCall = fetchMock.mock.calls.find(([url, init]) => (
      url.endsWith('/income/one-time') && init?.method === 'POST'
    ));
    expect(createCall).toBeTruthy();
    const requestBody = JSON.parse(createCall?.[1]?.body as string) as Record<string, unknown>;
    expect(requestBody).toEqual({
      source: 'SALARY',
      description: 'Monthly salary',
      amount: '1234.50',
      incomeDate: record.incomeDate,
    });
  });
});
