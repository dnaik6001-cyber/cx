import { ReactNode } from 'react';
import { Link } from 'react-router-dom';

interface AuthPageLayoutProps {
  eyebrow: string;
  title: string;
  description: string;
  children: ReactNode;
}

export default function AuthPageLayout({
  eyebrow,
  title,
  description,
  children,
}: AuthPageLayoutProps) {
  return (
    <main className="min-h-screen bg-slate-50 px-5 py-8 text-ink sm:px-10">
      <div className="mx-auto flex min-h-[85vh] max-w-6xl flex-col">
        <header className="flex items-center gap-3">
          <span aria-hidden="true" className="grid h-10 w-10 place-items-center rounded-xl bg-forest text-lg font-bold text-white">
            F
          </span>
          <Link className="text-lg font-semibold tracking-tight" to="/">FinPilot AI</Link>
        </header>
        <div className="my-auto grid items-center gap-12 py-16 md:grid-cols-2 md:gap-20">
          <section className="max-w-lg">
            <p className="mb-4 text-sm font-semibold uppercase tracking-[0.18em] text-forest">
              {eyebrow}
            </p>
            <h1 className="text-4xl font-semibold tracking-tight sm:text-5xl">{title}</h1>
            <p className="mt-5 text-base leading-7 text-slate-600">{description}</p>
          </section>
          <section className="w-full max-w-md rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-9">
            {children}
          </section>
        </div>
        <footer className="border-t border-slate-200 pt-5 text-sm text-slate-500">
          Built for a more confident financial future.
        </footer>
      </div>
    </main>
  );
}
