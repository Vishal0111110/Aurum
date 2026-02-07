import { useState } from 'react';
import { Position } from '@/types';
import { PieChart, Pie, Cell, ResponsiveContainer, Tooltip } from 'recharts';
import ChartDetailModal from './ChartDetailModal';

interface AllocationChartProps {
  positions: Position[];
}

const COLORS = ['#3b82f6', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6', '#ec4899', '#06b6d4', '#84cc16'];

export default function AllocationChart({ positions }: AllocationChartProps) {
  const [viewType, setViewType] = useState<'value' | 'risk'>('value');
  const [showDetailModal, setShowDetailModal] = useState(false);

  if (positions.length === 0) {
    return (
      <div className="bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-6 min-h-[360px] overflow-visible">
        <div className="flex items-center justify-between mb-6">
          <h3 className="text-base font-semibold text-gray-900 dark:text-gray-100">Portfolio Allocation</h3>
          <div className="flex gap-2">
            <button
              onClick={() => setViewType('value')}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide transition-all border ${
                viewType === 'value'
                  ? 'bg-red-600 text-white border-red-600'
                  : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
              }`}
            >
              Value
            </button>
            <button
              onClick={() => setViewType('risk')}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide transition-all border ${
                viewType === 'risk'
                  ? 'bg-red-600 text-white border-red-600'
                  : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
              }`}
            >
              Risk
            </button>
          </div>
        </div>
        <div className="h-64 flex items-center justify-center text-gray-500">
          <div className="text-center">
            <p className="text-sm">No positions to display</p>
            <p className="text-xs text-gray-400 mt-1">Add positions to see allocation</p>
          </div>
        </div>
      </div>
    );
  }

  // Aggregate positions by symbol for the chart
  let chartData = positions.map((pos, idx) => ({
    name: pos.symbol,
    value: viewType === 'value' ? pos.costBasis : pos.riskScore,
    color: COLORS[idx % COLORS.length],
  }));

  // Filter out zero or negative values
  chartData = chartData.filter(d => d.value > 0);

  // If risk view has no data, fall back to value view
  if (chartData.length === 0 && viewType === 'risk') {
    chartData = positions.map((pos, idx) => ({
      name: pos.symbol,
      value: pos.costBasis,
      color: COLORS[idx % COLORS.length],
    })).filter(d => d.value > 0);
  }

  const totalValue = chartData.reduce((sum, d) => sum + d.value, 0);

  if (chartData.length === 0) {
    return (
      <div className="bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-6 min-h-[360px] overflow-visible">
        <div className="flex items-center justify-between mb-6">
          <h3 className="text-base font-semibold text-gray-900 dark:text-gray-100">Portfolio Allocation</h3>
          <div className="flex gap-2">
            <button
              onClick={() => setViewType('value')}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide transition-all border ${
                viewType === 'value'
                  ? 'bg-red-600 text-white border-red-600'
                  : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
              }`}
            >
              Value
            </button>
            <button
              onClick={() => setViewType('risk')}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide transition-all border ${
                viewType === 'risk'
                  ? 'bg-red-600 text-white border-red-600'
                  : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
              }`}
            >
              Risk
            </button>
          </div>
        </div>
        <div className="h-64 flex items-center justify-center text-gray-500">
          <div className="text-center">
            <p className="text-sm">No data available</p>
            <p className="text-xs text-gray-400 mt-1">Try switching views</p>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-4 min-h-[380px] overflow-visible">
      <div className="flex items-center justify-between mb-4">
        <div>
          <h3 className="text-base font-semibold text-gray-900 dark:text-gray-100">Portfolio Allocation</h3>
          <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
            {viewType === 'value' ? 'By Cost Basis' : 'By Risk Score'}
          </p>
        </div>
        <div className="flex gap-2">
          <button
            onClick={() => setViewType('value')}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide transition-all border ${
              viewType === 'value'
                ? 'bg-red-600 text-white border-red-600'
                : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
            }`}
          >
            Value
          </button>
          <button
            onClick={() => setViewType('risk')}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide transition-all border ${
              viewType === 'risk'
                ? 'bg-red-600 text-white border-red-600'
                : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
            }`}
          >
            Risk
          </button>
        </div>
      </div>

      <div className="flex flex-col lg:flex-row gap-4">
        <div className="flex-1 min-w-0 cursor-pointer hover:opacity-80 transition-opacity" onClick={() => setShowDetailModal(true)}>
          <div className="h-[280px]">
            <ResponsiveContainer width="100%" height="100%">
            <PieChart>
              <Pie
                data={chartData}
                cx="50%"
                cy="50%"
                innerRadius="55%"
                outerRadius="80%"
                paddingAngle={2}
                dataKey="value"
              >
                {chartData.map((entry, index) => (
                  <Cell key={`cell-${index}`} fill={entry.color} />
                ))}
              </Pie>
              <Tooltip
                formatter={(value) => `$${Number(value).toFixed(0)}`}
                contentStyle={{
                  backgroundColor: 'rgba(255, 255, 255, 0.98)',
                  border: '1px solid rgba(229, 231, 235, 0.8)',
                  borderRadius: '10px',
                  color: '#111827',
                }}
                labelStyle={{ color: '#111827' }}
              />
            </PieChart>
            </ResponsiveContainer>
          </div>
          <p className="text-xs text-gray-500 dark:text-gray-400 text-center mt-2">Click to view details</p>
        </div>

        {/* Legend */}
        <div className="flex flex-col justify-center gap-2 lg:max-h-[240px] overflow-auto pr-1">
          {chartData.map((item, idx) => {
            const percent = totalValue > 0 ? ((item.value / totalValue) * 100).toFixed(1) : '0.0';
            return (
              <div key={idx} className="flex items-center gap-2 text-xs cursor-pointer hover:bg-gray-50 dark:hover:bg-gray-700/50 px-2 py-1 rounded transition-colors">
                <div
                  className="w-3 h-3 rounded-full flex-shrink-0"
                  style={{ backgroundColor: item.color }}
                ></div>
                <span className="text-gray-700 dark:text-gray-400 min-w-fit">{item.name}</span>
                <span className="text-gray-500 dark:text-gray-500 font-medium ml-auto">{percent}%</span>
              </div>
            );
          })}
        </div>
      </div>

      <ChartDetailModal
        isOpen={showDetailModal}
        onClose={() => setShowDetailModal(false)}
        title={`Portfolio Allocation (${viewType === 'value' ? 'By Cost Basis' : 'By Risk Score'})`}
        data={chartData.map(d => ({
          name: d.name,
          value: d.value,
          color: d.color,
          percentage: totalValue > 0 ? (d.value / totalValue) * 100 : 0,
        }))}
        viewType="allocation"
      />
    </div>
  );
}
