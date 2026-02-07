import { useEffect, useMemo, useState } from 'react';
import { apiClient } from '@/api/client';

type Summary = {
  startDate?: string | null;
  endDate?: string | null;
  lastUpdated?: string;
  demo?: boolean;
  totalDecisions: number;
  winRate: number;
  avgHoldDays: number;
  avgReturnPercent: number;
  avgDrawdownPercent: number;
  bestHour?: number | null;
  worstHour?: number | null;
  patterns: Array<{
    id: number;
    name: string;
    confidence: number;
    validationStatus: string;
    firstDetectedAt: string;
  }>;
  metrics: Array<{
    metricName: string;
    metricValue: number;
  }>;
  agentReliability: Array<{
    agentType: string;
    accuracyPercent: number;
    disagreements: number;
    updatedAt: string;
  }>;
};

type Heatmap = {
  demo?: boolean;
  periods: string[];
  rows: Array<{ bias: string; values: number[] }>;
};

const rangeOptions = [
  { label: '30D', days: 30 },
  { label: '90D', days: 90 },
  { label: '180D', days: 180 }
];

const formatDate = (date: Date) => date.toISOString().slice(0, 10);

const formatHour = (hour?: number | null) => {
  if (hour === null || hour === undefined) return 'N/A';
  const value = hour % 24;
  const suffix = value >= 12 ? 'PM' : 'AM';
  const display = value % 12 === 0 ? 12 : value % 12;
  return `${display}${suffix}`;
};

const formatPercent = (value?: number) => {
  if (value === null || value === undefined || Number.isNaN(value)) return '0.00%';
  return `${Number(value).toFixed(2)}%`;
};

const formatNumber = (value?: number) => {
  if (value === null || value === undefined || Number.isNaN(value)) return '0';
  return Number(value).toLocaleString();
};

export default function BehavioralAnalytics() {
  const [rangeDays, setRangeDays] = useState(30);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [heatmap, setHeatmap] = useState<Heatmap | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { from, to } = useMemo(() => {
    const end = new Date();
    const start = new Date();
    start.setDate(end.getDate() - rangeDays);
    return { from: formatDate(start), to: formatDate(end) };
  }, [rangeDays]);

  useEffect(() => {
    let cancelled = false;
    const load = async () => {
      try {
        setLoading(true);
        setError(null);
        const [summaryData, heatmapData] = await Promise.all([
          apiClient.getBehaviorSummary(from, to),
          apiClient.getBehaviorHeatmap(from, to)
        ]);
        if (cancelled) return;
        setSummary(summaryData);
        setHeatmap(heatmapData);
      } catch (err) {
        if (cancelled) return;
        setError('Unable to load behavioral analytics.');
      } finally {
        if (!cancelled) setLoading(false);
      }
    };
    load();
    return () => {
      cancelled = true;
    };
  }, [from, to]);

  return (
    <div className="h-full flex flex-col gap-5 p-5 overflow-auto">
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white">Behavioral Analytics</h1>
            {summary?.demo && (
              <span className="text-[11px] font-semibold uppercase tracking-wide px-2 py-1 rounded-full bg-red-50 text-red-600 dark:bg-red-500/10 dark:text-red-300 border border-red-200/70 dark:border-red-500/30">
                Demo
              </span>
            )}
          </div>
          <p className="text-sm text-gray-500 dark:text-gray-400 mt-1">
            Detect patterns, biases, and improve decision quality over time.
          </p>
        </div>
        <div className="flex items-center gap-2">
          {rangeOptions.map((option) => (
            <button
              key={option.days}
              onClick={() => setRangeDays(option.days)}
              className={`px-3 py-2 text-sm rounded-lg border transition-colors ${
                rangeDays === option.days
                  ? 'bg-red-600 text-white border-red-600'
                  : 'bg-white/80 dark:bg-gray-900/40 text-gray-700 dark:text-gray-200 border-gray-200/70 dark:border-gray-700/70 hover:border-red-500/60'
              }`}
            >
              {option.label}
            </button>
          ))}
        </div>
      </div>

      {error && (
        <div className="bg-red-50 dark:bg-red-500/10 border border-red-200/70 dark:border-red-500/30 rounded-lg p-3 text-sm text-red-600 dark:text-red-300">
          {error}
        </div>
      )}

      <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-4">
        <div className="rounded-xl border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40 p-5">
          <p className="text-xs uppercase tracking-wide text-gray-500">Total Decisions</p>
          <p className="mt-2 text-2xl font-semibold text-gray-900 dark:text-gray-100">
            {formatNumber(summary?.totalDecisions)}
          </p>
        </div>
        <div className="rounded-xl border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40 p-5">
          <p className="text-xs uppercase tracking-wide text-gray-500">Win Rate</p>
          <p className="mt-2 text-2xl font-semibold text-emerald-600 dark:text-emerald-400">
            {formatPercent(summary?.winRate)}
          </p>
        </div>
        <div className="rounded-xl border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40 p-5">
          <p className="text-xs uppercase tracking-wide text-gray-500">Avg Hold Days</p>
          <p className="mt-2 text-2xl font-semibold text-gray-900 dark:text-gray-100">
            {formatNumber(summary?.avgHoldDays)}
          </p>
        </div>
        <div className="rounded-xl border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40 p-5">
          <p className="text-xs uppercase tracking-wide text-gray-500">Avg Return</p>
          <p className="mt-2 text-2xl font-semibold text-emerald-600 dark:text-emerald-400">
            {formatPercent(summary?.avgReturnPercent)}
          </p>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 xl:grid-cols-2">
        <div className="rounded-xl border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40 p-5">
          <div className="flex items-center justify-between">
            <h3 className="text-lg font-semibold">Pattern Overview</h3>
            <span className="text-xs text-gray-500">{summary?.patterns?.length || 0} detected</span>
          </div>
          <div className="mt-4 space-y-3">
            {summary?.patterns?.length ? (
              summary.patterns.map((pattern) => (
                <div
                  key={pattern.id}
                  className="flex items-center justify-between rounded-lg border border-gray-200/70 dark:border-gray-700/70 px-4 py-3"
                >
                  <div>
                    <p className="text-sm font-medium text-gray-900 dark:text-gray-100">{pattern.name}</p>
                    <p className="text-xs text-gray-500">{pattern.validationStatus}</p>
                  </div>
                  <div className="text-sm font-semibold text-gray-900 dark:text-gray-100">
                    {formatPercent(pattern.confidence)}
                  </div>
                </div>
              ))
            ) : (
              <div className="text-sm text-gray-500">No patterns detected yet.</div>
            )}
          </div>
        </div>

        <div className="rounded-xl border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40 p-5">
          <div className="flex items-center justify-between">
            <h3 className="text-lg font-semibold">Decision Quality Metrics</h3>
            <span className="text-xs text-gray-500">Updated {summary?.lastUpdated ? new Date(summary.lastUpdated).toLocaleDateString() : '—'}</span>
          </div>
          <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2">
            {summary?.metrics?.length ? (
              summary.metrics.map((metric) => (
                <div key={metric.metricName} className="rounded-lg border border-gray-200/70 dark:border-gray-700/70 px-4 py-3">
                  <p className="text-xs text-gray-500">{metric.metricName}</p>
                  <p className="mt-2 text-lg font-semibold text-gray-900 dark:text-gray-100">
                    {formatNumber(metric.metricValue)}
                  </p>
                </div>
              ))
            ) : (
              <div className="text-sm text-gray-500">No metrics available.</div>
            )}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 xl:grid-cols-3">
        <div className="xl:col-span-2 rounded-xl border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40 p-5">
          <div className="flex items-center justify-between">
            <h3 className="text-lg font-semibold">Bias Heatmap</h3>
            <span className="text-xs text-gray-500">Signal strength</span>
          </div>
          <div className="mt-4 overflow-x-auto">
            {heatmap?.rows?.length ? (
              <div className="min-w-[420px]">
                <div className="grid grid-cols-[160px_repeat(6,minmax(40px,1fr))] gap-2 text-xs text-gray-500">
                  <div></div>
                  {heatmap.periods.slice(0, 6).map((period) => (
                    <div key={period} className="text-center">{period}</div>
                  ))}
                </div>
                <div className="mt-2 space-y-2">
                  {heatmap.rows.map((row) => (
                    <div key={row.bias} className="grid grid-cols-[160px_repeat(6,minmax(40px,1fr))] gap-2 items-center">
                      <div className="text-sm text-gray-700 dark:text-gray-200">{row.bias}</div>
                      {row.values.slice(0, 6).map((value, index) => (
                        <div
                          key={`${row.bias}-${index}`}
                          className="h-9 rounded-md border border-gray-200/70 dark:border-gray-700/70 flex items-center justify-center text-xs text-gray-700 dark:text-gray-200"
                          style={{
                            backgroundColor: `rgba(220, 38, 38, ${Math.min(0.7, (value || 0) / 100)})`
                          }}
                        >
                          {Math.round(value || 0)}
                        </div>
                      ))}
                    </div>
                  ))}
                </div>
              </div>
            ) : (
              <div className="text-sm text-gray-500">No heatmap data yet.</div>
            )}
          </div>
        </div>

        <div className="rounded-xl border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40 p-5 space-y-4">
          <div>
            <h3 className="text-lg font-semibold">Timing Insights</h3>
            <p className="text-xs text-gray-500">Best vs worst decision windows</p>
          </div>
          <div className="rounded-lg border border-gray-200/70 dark:border-gray-700/70 px-4 py-3">
            <p className="text-xs text-gray-500">Best Hour</p>
            <p className="mt-2 text-lg font-semibold text-emerald-600 dark:text-emerald-400">
              {formatHour(summary?.bestHour)}
            </p>
          </div>
          <div className="rounded-lg border border-gray-200/70 dark:border-gray-700/70 px-4 py-3">
            <p className="text-xs text-gray-500">Worst Hour</p>
            <p className="mt-2 text-lg font-semibold text-red-500 dark:text-red-400">
              {formatHour(summary?.worstHour)}
            </p>
          </div>
        </div>
      </div>

      <div className="rounded-xl border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40 p-5">
        <div className="flex items-center justify-between">
          <h3 className="text-lg font-semibold">Agent Reliability</h3>
          <span className="text-xs text-gray-500">Based on disagreements</span>
        </div>
        <div className="mt-4 grid grid-cols-1 gap-3 md:grid-cols-3">
          {summary?.agentReliability?.length ? (
            summary.agentReliability.map((agent) => (
              <div key={agent.agentType} className="rounded-lg border border-gray-200/70 dark:border-gray-700/70 px-4 py-3">
                <p className="text-xs text-gray-500">{agent.agentType}</p>
                <p className="mt-2 text-lg font-semibold text-gray-900 dark:text-gray-100">
                  {formatPercent(agent.accuracyPercent)}
                </p>
                <p className="text-xs text-gray-500 mt-1">{formatNumber(agent.disagreements)} disagreements</p>
              </div>
            ))
          ) : (
            <div className="text-sm text-gray-500">No disagreement history yet.</div>
          )}
        </div>
      </div>

      {loading && (
        <div className="text-sm text-gray-500">Loading behavioral analytics…</div>
      )}
    </div>
  );
}
