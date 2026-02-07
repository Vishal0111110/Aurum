import { useNavigate } from 'react-router-dom';
import { ArrowRight, ShieldCheck, Sparkles, TrendingUp } from 'lucide-react';

export default function Onboarding() {
  const navigate = useNavigate();

  return (
    <div className="min-h-full h-full flex items-center justify-center p-6">
      <div className="relative w-full max-w-5xl">
        <div className="absolute -inset-4 rounded-3xl bg-gradient-to-r from-red-500/20 via-rose-400/10 to-amber-400/10 blur-2xl" />
        <div className="relative overflow-hidden rounded-3xl border border-gray-200/70 dark:border-gray-700/60 bg-white/80 dark:bg-gray-900/70 shadow-2xl">
          <div className="grid grid-cols-1 lg:grid-cols-2">
            <div className="p-8 lg:p-10 text-center">
              <div className="inline-flex items-center gap-2 rounded-full border border-red-500/30 bg-red-500/10 px-3 py-1 text-[11px] font-semibold uppercase tracking-wide text-red-600 dark:text-red-400">
                <Sparkles size={14} />
                Aurum Workspace
              </div>
              <h1 className="mt-5 text-3xl lg:text-4xl font-semibold tracking-tight text-gray-900 dark:text-white">
                Build clarity across every position.
              </h1>
              <p className="mt-3 text-sm leading-relaxed text-gray-600 dark:text-gray-300">
                Get a unified portfolio view, live intelligence, and behavioral signals with a single source of truth. Start with the overview and expand into risk, research, and agent insights.
              </p>

              <div className="mt-6 grid gap-3 text-left">
                {[
                  {
                    icon: TrendingUp,
                    title: 'Real-time portfolio signals',
                    text: 'Track allocation, performance, and momentum in one place.'
                  },
                  {
                    icon: ShieldCheck,
                    title: 'Risk and behavior guardrails',
                    text: 'Surface exposure shifts and reduce overtrading.'
                  },
                  {
                    icon: Sparkles,
                    title: 'Intelligence-powered insights',
                    text: 'Daily briefs, alerts, and research at your fingertips.'
                  }
                ].map((item) => (
                  <div
                    key={item.title}
                    className="flex items-start gap-3 rounded-xl border border-gray-200/70 dark:border-gray-700/60 bg-white/70 dark:bg-gray-900/50 px-4 py-3"
                  >
                    <div className="mt-0.5 rounded-lg bg-red-500/10 p-2 text-red-600 dark:text-red-400">
                      <item.icon size={16} />
                    </div>
                    <div>
                      <div className="text-sm font-semibold text-gray-900 dark:text-white">{item.title}</div>
                      <div className="text-[12px] text-gray-600 dark:text-gray-300">{item.text}</div>
                    </div>
                  </div>
                ))}
              </div>

              <div className="mt-7 flex flex-wrap items-center justify-center gap-3">
                <button
                  onClick={() => navigate('/overview')}
                  className="inline-flex items-center gap-2 rounded-lg bg-red-600 px-5 py-2.5 text-sm font-semibold text-white shadow-lg shadow-red-600/20 hover:bg-red-700 transition-colors"
                >
                  Get started
                  <ArrowRight size={16} />
                </button>
                <span className="text-xs text-gray-500 dark:text-gray-400">
                  You can return here anytime.
                </span>
              </div>
            </div>

            <div className="relative border-t lg:border-t-0 lg:border-l border-gray-200/70 dark:border-gray-700/60 bg-gradient-to-b from-gray-50/60 via-white/40 to-white/80 dark:from-gray-950/60 dark:via-gray-900/70 dark:to-gray-900/80 p-8 lg:p-10">
              <div className="rounded-2xl border border-gray-200/70 dark:border-gray-700/60 bg-white/80 dark:bg-gray-900/70 p-6 shadow-xl">
                <div className="text-[11px] uppercase tracking-wide text-gray-500 dark:text-gray-400">Preview</div>
                <div className="mt-2 text-lg font-semibold text-gray-900 dark:text-white">Portfolio Overview</div>
                <p className="mt-1 text-[12px] text-gray-600 dark:text-gray-300">
                  Snapshot of total value, allocation mix, and performance trendlines.
                </p>
                <div className="mt-4 grid grid-cols-2 gap-3 text-xs">
                  {[
                    { label: 'Total Value', value: '$125,000', tone: 'text-emerald-500' },
                    { label: 'Return', value: '+4.6%', tone: 'text-emerald-500' },
                    { label: 'Risk Score', value: 'Moderate', tone: 'text-amber-500' },
                    { label: 'Positions', value: '18', tone: 'text-gray-700 dark:text-gray-200' }
                  ].map((stat) => (
                    <div
                      key={stat.label}
                      className="rounded-lg border border-gray-200/70 dark:border-gray-700/60 bg-white/70 dark:bg-gray-900/60 p-3"
                    >
                      <div className="text-[10px] uppercase tracking-wide text-gray-500 dark:text-gray-400">{stat.label}</div>
                      <div className={`mt-1 text-sm font-semibold ${stat.tone}`}>{stat.value}</div>
                    </div>
                  ))}
                </div>
              </div>

              <div className="mt-6 rounded-2xl border border-gray-200/70 dark:border-gray-700/60 bg-white/80 dark:bg-gray-900/70 p-6 shadow-xl">
                <div className="text-[11px] uppercase tracking-wide text-gray-500 dark:text-gray-400">Next Steps</div>
                <div className="mt-3 space-y-3 text-sm text-gray-700 dark:text-gray-200">
                  <div className="flex items-start gap-2">
                    <span className="mt-1 h-2 w-2 rounded-full bg-red-500" />
                    Review portfolio allocation and rebalance priorities.
                  </div>
                  <div className="flex items-start gap-2">
                    <span className="mt-1 h-2 w-2 rounded-full bg-emerald-500" />
                    Check live intelligence for market catalysts.
                  </div>
                  <div className="flex items-start gap-2">
                    <span className="mt-1 h-2 w-2 rounded-full bg-amber-500" />
                    Open the risk view for exposure diagnostics.
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
