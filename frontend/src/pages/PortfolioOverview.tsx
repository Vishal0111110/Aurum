import { useEffect, useMemo, useState } from 'react';
import { useAppStore } from '@/store/appStore';
import { apiClient } from '@/api/client';
import { TIME_RANGES } from '@/utils/constants';
import { getPnLColorClass } from '@/utils/helpers';
import AllocationChart from '@/components/portfolio/AllocationChart';
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

type TooltipPosition = {
  symbol: string;
  unrealizedPnL: number;
  unrealizedPnLPercent: number;
};

export default function PortfolioOverview() {
  const { portfolio, loading } = useAppStore();
  const [timeRange, setTimeRange] = useState('week');
  const [performanceHistory, setPerformanceHistory] = useState<any>(null);

  useEffect(() => {
    const fetchPerformanceData = async () => {
      try {
        const perfHistory = await apiClient.getPerformanceHistory(timeRange);
        setPerformanceHistory(perfHistory);
      } catch (error) {
        console.error('Failed to fetch performance history:', error);
      }
    };

    fetchPerformanceData();
  }, [timeRange]);

  const chartData = useMemo(() => {
    return (performanceHistory?.dataPoints || []).map((point: any) => ({
      timestamp: point.timestamp,
      assets: Number(point.portfolioValue || 0),
      returnPercentage: Number(point.returnPercentage || 0)
    }));
  }, [performanceHistory]);

  const latestPoint = useMemo(() => {
    if (!chartData.length) return null;
    return chartData[chartData.length - 1];
  }, [chartData]);

  const tooltipPositions = useMemo<TooltipPosition[]>(() => {
    return (portfolio?.positions || [])
      .map((position) => ({
        symbol: position.symbol,
        unrealizedPnL: Number(position.unrealizedPnL || 0),
        unrealizedPnLPercent: Number(position.unrealizedPnLPercent || 0)
      }))
      .sort((a, b) => b.unrealizedPnLPercent - a.unrealizedPnLPercent);
  }, [portfolio?.positions]);

  const renderTooltip = ({ active, payload, label }: any) => {
    if (!active || !payload?.length) return null;

    const assetsValue = payload.find((item: any) => item.dataKey === 'assets')?.value ?? 0;
    const returnValue = payload.find((item: any) => item.dataKey === 'returnPercentage')?.value ?? 0;

    return (
      <div className="rounded-xl bg-gray-900/95 text-white shadow-lg px-3.5 py-3 min-w-[220px]">
        <div className="text-[11px] uppercase tracking-wide text-gray-400">
          {new Date(label).toLocaleString()}
        </div>
        <div className="mt-2 space-y-1 text-sm">
          <div className="flex items-center justify-between">
            <span className="text-gray-300">Assets</span>
            <span className="font-semibold">${Number(assetsValue).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</span>
          </div>
          <div className="flex items-center justify-between">
            <span className="text-gray-300">Return</span>
            <span className={`font-semibold ${getPnLColorClass(Number(returnValue))}`}>
              {Number(returnValue).toFixed(2)}%
            </span>
          </div>
        </div>

        {tooltipPositions.length > 0 && (
          <div className="mt-3 border-t border-white/10 pt-2">
            <div className="text-[11px] uppercase tracking-wide text-gray-400">Asset performance</div>
            <div className="mt-1.5 max-h-40 overflow-auto space-y-1 pr-1">
              {tooltipPositions.map((position) => (
                <div key={position.symbol} className="flex items-center justify-between text-xs">
                  <span className="text-gray-200 font-medium">{position.symbol}</span>
                  <span className={`${getPnLColorClass(position.unrealizedPnLPercent)} tabular-nums`}>
                    {position.unrealizedPnLPercent >= 0 ? '+' : ''}{position.unrealizedPnLPercent.toFixed(2)}%
                  </span>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    );
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-full">
        <div className="text-gray-500">Loading portfolio overview...</div>
      </div>
    );
  }

  return (
    <div className="h-full flex flex-col gap-5 p-5 overflow-auto">
      <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white">Portfolio Overview</h1>
          <p className="text-sm text-gray-500 dark:text-gray-400">Assets, performance, and allocation at a glance.</p>
        </div>
        <select
          value={timeRange}
          onChange={(e) => setTimeRange(e.target.value)}
          className="px-3 py-2 text-sm border border-gray-200/80 dark:border-gray-700/80 rounded-lg bg-white/80 dark:bg-gray-800/80 text-gray-700 dark:text-gray-200 shadow-sm focus:outline-none focus:ring-2 focus:ring-red-500/20"
        >
          {TIME_RANGES.map((range) => (
            <option key={range.value} value={range.value}>
              {range.label}
            </option>
          ))}
        </select>
      </div>

      <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/60 rounded-lg">
        <div className="grid grid-cols-1 md:grid-cols-4 divide-y md:divide-y-0 md:divide-x divide-gray-200/70 dark:divide-gray-700/60">
          <div className="px-4 py-3">
            <div className="text-[10px] uppercase tracking-wide text-gray-500 mb-1">Current Assets</div>
            <div className="text-lg font-semibold text-gray-900 dark:text-white tabular-nums">
              ${portfolio?.totalValue?.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }) || '0.00'}
            </div>
          </div>
          <div className="px-4 py-3">
            <div className="text-[10px] uppercase tracking-wide text-gray-500 mb-1">Unrealized P&L</div>
            <div className={`text-lg font-semibold tabular-nums ${getPnLColorClass(portfolio?.todayPnL || 0)}`}>
              ${portfolio?.todayPnL?.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }) || '0.00'}
            </div>
          </div>
          <div className="px-4 py-3">
            <div className="text-[10px] uppercase tracking-wide text-gray-500 mb-1">Positions</div>
            <div className="text-lg font-semibold text-gray-900 dark:text-white tabular-nums">{portfolio?.positions?.length || 0}</div>
          </div>
          <div className="px-4 py-3">
            <div className="text-[10px] uppercase tracking-wide text-gray-500 mb-1">Latest Return</div>
            <div className="text-lg font-semibold text-gray-900 dark:text-white tabular-nums">
              {latestPoint ? `${latestPoint.returnPercentage.toFixed(2)}%` : '—'}
            </div>
            {latestPoint && (
              <div className="text-[11px] text-gray-500 mt-0.5">
                ${latestPoint.assets.toLocaleString(undefined, { minimumFractionDigits: 0, maximumFractionDigits: 0 })}
              </div>
            )}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-5">
        <div className="xl:col-span-2 bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/60 rounded-lg p-4">
          <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-2.5 mb-3">
            <div>
              <h2 className="text-base font-semibold text-gray-900 dark:text-white">Assets & Return</h2>
              <p className="text-[11px] text-gray-500 dark:text-gray-400">Performance over the selected period.</p>
            </div>
            <div className="flex items-center gap-3 text-xs text-gray-500 dark:text-gray-400">
              <span className="flex items-center gap-1"><span className="h-2 w-2 rounded-full bg-red-500"></span>Assets</span>
              <span className="flex items-center gap-1"><span className="h-2 w-2 rounded-full bg-emerald-500"></span>Return</span>
              <span className="hidden md:inline">•</span>
              <span className="text-gray-400 dark:text-gray-500">
                {TIME_RANGES.find((range) => range.value === timeRange)?.label || timeRange}
              </span>
            </div>
          </div>
          {chartData.length > 0 ? (
            <div className="h-60">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" opacity={0.2} />
                  <XAxis
                    dataKey="timestamp"
                    tickFormatter={(value: any) => new Date(value).toLocaleDateString()}
                    stroke="#9ca3af"
                    style={{ fontSize: '12px' }}
                  />
                  <YAxis
                    yAxisId="assets"
                    tickFormatter={(value: number) => `$${Math.round(value / 1000)}k`}
                    stroke="#9ca3af"
                    style={{ fontSize: '12px' }}
                  />
                  <YAxis
                    yAxisId="return"
                    orientation="right"
                    tickFormatter={(value: number) => `${value.toFixed(1)}%`}
                    stroke="#9ca3af"
                    style={{ fontSize: '12px' }}
                  />
                  <Tooltip content={renderTooltip} />
                  <Line
                    yAxisId="assets"
                    type="monotone"
                    dataKey="assets"
                    stroke="#ef4444"
                    strokeWidth={2}
                    dot={false}
                    activeDot={{ r: 4, strokeWidth: 2, stroke: '#fff', fill: '#ef4444' }}
                  />
                  <Line
                    yAxisId="return"
                    type="monotone"
                    dataKey="returnPercentage"
                    stroke="#10b981"
                    strokeWidth={2}
                    dot={false}
                    activeDot={{ r: 4, strokeWidth: 2, stroke: '#fff', fill: '#10b981' }}
                  />
                </LineChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <div className="h-60 flex items-center justify-center text-gray-500">Loading performance...</div>
          )}
        </div>

        <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/60 rounded-lg p-4 min-h-[320px] overflow-visible">
          <h2 className="text-base font-semibold text-gray-900 dark:text-white mb-4">Allocation</h2>
          <AllocationChart positions={portfolio?.positions || []} />
        </div>
      </div>
    </div>
  );
}
