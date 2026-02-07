import { useState } from 'react';
import ChartDetailModal from './ChartDetailModal';
import type { RiskDecomposition } from '@/types';

interface RiskDecompositionChartProps {
  riskData: RiskDecomposition | null;
  loading?: boolean;
  compact?: boolean;
}

const getRiskColor = (level: string): string => {
  switch (level) {
    case 'HIGH':
      return '#ef4444';
    case 'MEDIUM':
      return '#f59e0b';
    case 'LOW':
      return '#10b981';
    default:
      return '#6b7280';
  }
};

export default function RiskDecompositionChart({ riskData, loading, compact }: RiskDecompositionChartProps) {
  const [showDetailModal, setShowDetailModal] = useState(false);
  
  if (loading) {
    return (
      <div className="h-32 flex items-center justify-center text-gray-500 text-sm">
        <span>Loading risk data...</span>
      </div>
    );
  }

  if (!riskData || !riskData.assetRisks || Object.keys(riskData.assetRisks).length === 0) {
    return (
      <div className="h-32 flex flex-col items-center justify-center text-gray-500">
        <p className="text-sm">No risk data available</p>
      </div>
    );
  }

  const chartData = Object.entries(riskData.assetRisks).map(([ticker, risk]) => ({
    ticker,
    exposure: Number(risk.exposurePercent) || 0,
    level: risk.level,
    marketValue: Number(risk.marketValue) || 0,
    pnl: Number(risk.unrealizedPnL) || 0,
    volatility: Number(risk.volatility) || 0,
    beta: Number(risk.beta) || 0,
    var95: Number(risk.var95) || 0,
    sharpe: Number(risk.sharpeRatio) || 0,
  }));

  // For compact version (in Portfolio Dashboard), show simple list
  if (compact) {
    return (
      <>
        <div className="space-y-2 cursor-pointer" onClick={() => setShowDetailModal(true)}>
          {chartData.slice(0, 8).map((asset) => (
            <div
              key={asset.ticker}
              className="flex items-center gap-3 px-2 py-1 rounded-md hover:bg-gray-50/70 dark:hover:bg-gray-800/40 transition-colors"
            >
              <span className="text-xs font-medium text-gray-800 dark:text-gray-200 w-12">{asset.ticker}</span>
              <div className="flex-1">
                <div className="h-1.5 bg-gray-200/70 dark:bg-gray-700/60 rounded-full overflow-hidden">
                  <div
                    className={
                      asset.level === 'HIGH'
                        ? 'h-full bg-red-400/80'
                        : asset.level === 'MEDIUM'
                        ? 'h-full bg-amber-400/80'
                        : 'h-full bg-emerald-400/80'
                    }
                    style={{ width: `${Math.min(asset.exposure, 100)}%` }}
                  />
                </div>
              </div>
              <span className="text-xs text-gray-500 dark:text-gray-400 w-12 text-right tabular-nums">
                {asset.exposure.toFixed(1)}%
              </span>
            </div>
          ))}
        </div>
        
        {/* AI Insights Preview */}
        {riskData.aiInsights && (
          <div className="mt-3 rounded-md border border-gray-200/70 dark:border-gray-700/60 p-3">
            <div className="flex items-center justify-between text-xs">
              <span className="text-gray-500 dark:text-gray-400">AI Risk Score</span>
              <span className={`font-semibold ${
                riskData.aiInsights.riskScore >= 70 ? 'text-red-600 dark:text-red-400' :
                riskData.aiInsights.riskScore >= 50 ? 'text-amber-600 dark:text-amber-400' :
                'text-emerald-600 dark:text-emerald-400'
              }`}>
                {riskData.aiInsights.riskScore}
              </span>
            </div>
            <div className="mt-2 grid grid-cols-2 gap-2 text-[11px] text-gray-500 dark:text-gray-400">
              <div className="flex items-center justify-between">
                <span>Vol</span>
                <span className="font-medium text-gray-700 dark:text-gray-200">{riskData.aiInsights.portfolioVolatility.toFixed(1)}%</span>
              </div>
              <div className="flex items-center justify-between">
                <span>Beta</span>
                <span className="font-medium text-gray-700 dark:text-gray-200">{riskData.aiInsights.portfolioBeta.toFixed(2)}</span>
              </div>
            </div>
          </div>
        )}
        
        <p className="text-[11px] text-gray-500 dark:text-gray-400 text-center mt-2 cursor-pointer hover:text-gray-600">Click to view full analysis</p>
        
        <ChartDetailModal
          isOpen={showDetailModal}
          onClose={() => setShowDetailModal(false)}
          title="AI Risk Decomposition"
          data={chartData.map(d => ({
            name: d.ticker,
            value: d.marketValue,
            level: d.level,
            color: getRiskColor(d.level),
          }))}
          viewType="risk"
        />
      </>
    );
  }

  // Full version for RiskDecomposition page (simplified, since full page shows everything)
  return (
    <>
      <div className="space-y-4 cursor-pointer" onClick={() => setShowDetailModal(true)}>
        {/* Risk Summary */}
        <div className="grid grid-cols-3 gap-3">
          <div className="p-3 bg-gradient-to-br from-red-50 to-red-100 dark:from-red-900/20 dark:to-red-800/20 rounded-lg hover:shadow-md transition-shadow">
            <div className="text-xs text-red-600 dark:text-red-400 font-medium">High Risk Assets</div>
            <div className="text-xl font-bold text-red-700 dark:text-red-300 mt-1">
              {chartData.filter(d => d.level === 'HIGH').length}
            </div>
          </div>
          <div className="p-3 bg-gradient-to-br from-blue-50 to-blue-100 dark:from-blue-900/20 dark:to-blue-800/20 rounded-lg hover:shadow-md transition-shadow">
            <div className="text-xs text-blue-600 dark:text-blue-400 font-medium">Avg Volatility</div>
            <div className="text-xl font-bold text-blue-700 dark:text-blue-300 mt-1">
              {(chartData.reduce((sum, d) => sum + d.volatility, 0) / chartData.length).toFixed(1)}%
            </div>
          </div>
          <div className="p-3 bg-gradient-to-br from-green-50 to-green-100 dark:from-green-900/20 dark:to-green-800/20 rounded-lg hover:shadow-md transition-shadow">
            <div className="text-xs text-green-600 dark:text-green-400 font-medium">Avg Beta</div>
            <div className="text-xl font-bold text-green-700 dark:text-green-300 mt-1">
              {(chartData.reduce((sum, d) => sum + d.beta, 0) / chartData.length).toFixed(2)}
            </div>
          </div>
        </div>

        {/* Risk Level Table */}
        <div className="bg-gray-50 dark:bg-gray-700/30 rounded-lg border border-gray-200 dark:border-gray-700 overflow-hidden hover:border-gray-300 dark:hover:border-gray-600 transition-colors">
          <div className="px-4 py-3 border-b border-gray-200 dark:border-gray-700">
            <h4 className="text-sm font-semibold text-gray-700 dark:text-gray-300">Risk Breakdown</h4>
          </div>
          <div className="max-h-96 overflow-y-auto">
            {chartData.map((asset) => (
              <div 
                key={asset.ticker} 
                className="flex items-center gap-3 px-4 py-3 border-b border-gray-100 dark:border-gray-700/50 last:border-b-0 hover:bg-gray-100 dark:hover:bg-gray-600/30 transition-colors"
              >
                <div className="flex-shrink-0 w-3 h-6 rounded" style={{ backgroundColor: getRiskColor(asset.level) }}></div>
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="font-medium text-gray-900 dark:text-gray-100 text-sm">{asset.ticker}</span>
                    <span className={`text-xs px-2 py-1 rounded-full font-medium ${
                      asset.level === 'HIGH' ? 'bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-400' :
                      asset.level === 'MEDIUM' ? 'bg-yellow-100 dark:bg-yellow-900/30 text-yellow-700 dark:text-yellow-400' :
                      'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-400'
                    }`}>
                      {asset.level}
                    </span>
                  </div>
                  <div className="flex items-center gap-4 mt-1">
                    <span className="text-xs text-gray-500 dark:text-gray-400">
                      Exp: <span className="font-semibold text-gray-700 dark:text-gray-300">{asset.exposure.toFixed(1)}%</span>
                    </span>
                    <span className="text-xs text-gray-500 dark:text-gray-400">
                      Vol: <span className="font-semibold text-gray-700 dark:text-gray-300">{asset.volatility.toFixed(1)}%</span>
                    </span>
                    <span className="text-xs text-gray-500 dark:text-gray-400">
                      Beta: <span className="font-semibold text-gray-700 dark:text-gray-300">{asset.beta.toFixed(2)}</span>
                    </span>
                  </div>
                </div>
                <div className="text-right flex-shrink-0">
                  <span className={`text-sm font-semibold ${asset.pnl >= 0 ? 'text-green-600 dark:text-green-400' : 'text-red-600 dark:text-red-400'}`}>
                    {asset.pnl >= 0 ? '+' : ''}{asset.pnl.toFixed(0)}
                  </span>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      <p className="text-xs text-gray-500 dark:text-gray-400 text-center mt-4 cursor-pointer hover:text-gray-600">Click to view modal details</p>

      <ChartDetailModal
        isOpen={showDetailModal}
        onClose={() => setShowDetailModal(false)}
        title="AI Risk Analysis"
        data={chartData.map(d => ({
          name: d.ticker,
          value: d.marketValue,
          level: d.level,
          color: getRiskColor(d.level),
        }))}
        viewType="risk"
      />
    </>
  );
}
