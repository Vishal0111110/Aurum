import { useNavigate } from 'react-router-dom';
import { ArrowRight, Sparkles } from 'lucide-react';

export default function TitlePage() {
  const navigate = useNavigate();

  return (
    <div className="min-h-screen flex items-center justify-center p-6">
      <div className="relative w-full max-w-3xl mx-auto text-center">
        <div className="absolute -inset-6 rounded-[32px] bg-gradient-to-r from-red-500/25 via-rose-400/10 to-amber-400/10 blur-3xl" />
        <div className="relative overflow-hidden rounded-3xl border border-gray-200/70 dark:border-gray-700/60 bg-white/85 dark:bg-gray-900/75 shadow-2xl px-8 py-12">
          <div className="inline-flex items-center gap-2 rounded-full border border-red-500/30 bg-red-500/10 px-3 py-1 text-[11px] font-semibold uppercase tracking-wide text-red-600 dark:text-red-400">
            <Sparkles size={14} />
            Aurum
          </div>
          <h1 className="mt-6 text-4xl md:text-5xl font-semibold tracking-tight text-gray-900 dark:text-white">
            Precision portfolio intelligence.
          </h1>
          <p className="mt-4 text-sm md:text-base leading-relaxed text-gray-600 dark:text-gray-300">
            A focused workspace for allocation clarity, risk discipline, and market awareness.
          </p>
          <div className="mt-8 flex items-center justify-center">
            <button
              onClick={() => navigate('/onboarding')}
              className="inline-flex items-center gap-2 rounded-lg bg-red-600 px-6 py-3 text-sm font-semibold text-white shadow-lg shadow-red-600/20 hover:bg-red-700 transition-colors"
            >
              Continue
              <ArrowRight size={16} />
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
