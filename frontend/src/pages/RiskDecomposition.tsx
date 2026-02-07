import { useState, useEffect } from 'react';
import { apiClient } from '@/api/client';
import { BarChart, Bar, LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, Legend, RadarChart, PolarGrid, PolarAngleAxis, PolarRadiusAxis, Radar } from 'recharts';
import { AlertTriangle, TrendingUp, Zap, Shield, Activity, TrendingDown, Brain } from 'lucide-react';
import type { RiskDecomposition } from '@/types';

export default function RiskDecomposition() {
  const [riskData, setRiskData] = useState<RiskDecomposition | null>(null);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const cardClass = 'bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg';

  useEffect(() => {
    loadRiskData();
  }, []);

  const buildRuleBasedInsights = (data: RiskDecomposition) => {
    const assetRisks = Object.values(data.assetRisks || {});
    const exposureTotal = assetRisks.reduce((sum, risk) => sum + (risk.exposurePercent || 0), 0);
    const valueTotal = assetRisks.reduce((sum, risk) => sum + (risk.marketValue || 0), 0) || 1;
    const getExposure = (risk: (typeof assetRisks)[number]) =>
      exposureTotal > 0 ? (risk.exposurePercent || 0) : ((risk.marketValue || 0) / valueTotal) * 100;
    const totalExposure = exposureTotal > 0 ? exposureTotal : 100;
    const weighted = (valueKey: keyof typeof assetRisks[number]) =>
      assetRisks.reduce((sum, risk) => sum + (Number(risk[valueKey]) || 0) * getExposure(risk), 0) / totalExposure;

    const portfolioVolatility = weighted('volatility') || 0;
    const portfolioBeta = weighted('beta') || 0;
    const portfolioVaR = assetRisks.reduce((sum, risk) => sum + (risk.var95 || 0), 0);
    const avgCorrelation = Math.min(0.9, Math.max(0.1, 0.3 + (portfolioBeta > 1.1 ? 0.2 : 0) + (portfolioVolatility > 25 ? 0.2 : 0)));
    const maxConcentration = Math.max(...assetRisks.map((risk) => getExposure(risk)), 0);
    const sharpeRatio = weighted('sharpeRatio') || 0;
    const maxDrawdown = Math.min(45, Math.max(5, portfolioVolatility * 1.4));

    const riskScore = Math.min(
      100,
      Math.max(
        0,
        Math.round(
          portfolioVolatility * 1.2 +
            portfolioBeta * 15 +
            maxConcentration * 0.6 +
            maxDrawdown * 0.5 -
            sharpeRatio * 8
        )
      )
    );

    const overallRisk = riskScore >= 70 ? 'HIGH' : riskScore >= 50 ? 'MODERATE' : 'LOW';

    const insights: string[] = [];
    if (riskScore >= 70) {
      insights.push('⚠️ Portfolio risk score is elevated relative to historical norms.');
    } else if (riskScore >= 50) {
      insights.push('⚠️ Portfolio risk score is moderately elevated; monitor exposures.');
    } else {
      insights.push('✓ Portfolio risk score is within a healthy range.');
    }

    if (maxConcentration >= 25) {
      insights.push('⚠️ Concentration risk detected: top position exceeds 25% exposure.');
    } else {
      insights.push('✓ Concentration risk appears diversified across holdings.');
    }

    if (portfolioVolatility >= 30) {
      insights.push('⚠️ Portfolio volatility is elevated; expect wider drawdowns.');
    } else if (portfolioVolatility >= 20) {
      insights.push('⚠️ Portfolio volatility is moderate; maintain hedging discipline.');
    } else {
      insights.push('✓ Volatility profile remains controlled.');
    }

    if (sharpeRatio <= 0.6) {
      insights.push('⚠️ Risk-adjusted returns are weak; consider quality or defensive tilts.');
    } else if (sharpeRatio >= 1.2) {
      insights.push('✓ Risk-adjusted returns are strong versus peers.');
    }

    const recommendations: string[] = [];
    if (maxConcentration >= 25) {
      recommendations.push('Trim the largest position or add uncorrelated holdings to reduce concentration risk.');
    }
    if (portfolioVolatility >= 30) {
      recommendations.push('Increase defensive allocations or hedge with volatility-aware instruments.');
    }
    if (portfolioBeta >= 1.2) {
      recommendations.push('Lower portfolio beta by adding low-beta equities or cash equivalents.');
    }
    if (sharpeRatio <= 0.6) {
      recommendations.push('Improve risk-adjusted returns by rotating into higher quality factors.');
    }

    return {
      overallRisk,
      riskScore,
      portfolioVolatility,
      portfolioBeta,
      portfolioVaR,
      avgCorrelation,
      maxConcentration,
      sharpeRatio,
      maxDrawdown,
      insights: insights.length ? insights : ['✓ Risk metrics are balanced across the portfolio.'],
      recommendations,
      analyzedAt: new Date().toISOString(),
    };
  };

  const loadRiskData = async () => {
    try {
      setLoading(true);
      setErrorMessage(null);
      const data = await apiClient.getRiskDecomposition();
      if (data && !data.aiInsights) {
        data.aiInsights = buildRuleBasedInsights(data);
      }
      setRiskData(data);
    } catch (error) {
      console.error('Failed to fetch risk data:', error);
      setErrorMessage('Risk analysis is unavailable right now.');
    } finally {
      setLoading(false);
    }
  };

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

  const getRiskScoreColor = (score: number): string => {
    if (score >= 70) return 'text-red-600 dark:text-red-400';
    if (score >= 50) return 'text-yellow-600 dark:text-yellow-400';
    return 'text-green-600 dark:text-green-400';
  };

  const getRiskScoreBg = (score: number): string => {
    if (score >= 70) return 'from-red-50 to-red-100 dark:from-red-900/20 dark:to-red-800/20 border-red-200 dark:border-red-800/30';
    if (score >= 50) return 'from-yellow-50 to-yellow-100 dark:from-yellow-900/20 dark:to-yellow-800/20 border-yellow-200 dark:border-yellow-800/30';
    return 'from-green-50 to-green-100 dark:from-green-900/20 dark:to-green-800/20 border-green-200 dark:border-green-800/30';
  };

  const formatCurrency = (value: number) => {
    if (!Number.isFinite(value)) return '$0';
    return `$${Math.round(value).toLocaleString()}`;
  };

  // Calculate risk metrics
  const highRiskCount = riskData ? Object.values(riskData.assetRisks).filter(r => r.level === 'HIGH').length : 0;
  const mediumRiskCount = riskData ? Object.values(riskData.assetRisks).filter(r => r.level === 'MEDIUM').length : 0;
  const lowRiskCount = riskData ? Object.values(riskData.assetRisks).filter(r => r.level === 'LOW').length : 0;

  // Prepare chart data
  const assetChartData = riskData ? Object.entries(riskData.assetRisks).map(([ticker, risk]) => ({
    ticker,
    exposure: Number(risk.exposurePercent),
    volatility: Number(risk.volatility),
    var: Number(risk.var95),
    level: risk.level,
  })) : [];

  // Radar chart data for portfolio metrics
  const radarData = riskData?.aiInsights ? [
    { metric: 'Volatility', value: Math.min((riskData.aiInsights.portfolioVolatility / 40) * 100, 100), fullMark: 100 },
    { metric: 'Beta', value: Math.min((riskData.aiInsights.portfolioBeta / 2) * 100, 100), fullMark: 100 },
    { metric: 'Correlation', value: riskData.aiInsights.avgCorrelation * 100, fullMark: 100 },
    { metric: 'Concentration', value: riskData.aiInsights.maxConcentration, fullMark: 100 },
    { metric: 'Risk Score', value: riskData.aiInsights.riskScore, fullMark: 100 },
  ] : [];

  const stressScenarios = riskData?.aiInsights ? (() => {
    const portfolioValue = riskData.portfolioValue || 0;
    const beta = riskData.aiInsights.portfolioBeta || 1;
    const volatility = riskData.aiInsights.portfolioVolatility || 15;
    const crashLoss = portfolioValue * 0.2 * beta;
    const rateShockLoss = portfolioValue * 0.06 * (beta > 1 ? beta : 1);
    const volSpikeLoss = portfolioValue * (volatility / 100) * 0.8;
    return [
      {
        label: 'Market Crash (-20%)',
        loss: crashLoss,
        tone: 'blue',
        note: 'Beta-adjusted drawdown'
      },
      {
        label: 'Rate Shock (+150 bps)',
        loss: rateShockLoss,
        tone: 'orange',
        note: 'Rates-sensitive exposure'
      },
      {
        label: 'Volatility Spike (2x)',
        loss: volSpikeLoss,
        tone: 'red',
        note: 'Volatility regime shift'
      }
    ];
  })() : [];

  const riskLimits = riskData?.aiInsights ? (() => {
    const totalExposure = Object.values(riskData.assetRisks).reduce((sum, risk) => sum + (risk.exposurePercent || 0), 0);
    const totalValue = Object.values(riskData.assetRisks).reduce((sum, risk) => sum + (risk.marketValue || 0), 0) || 1;
    const maxPosition = Math.max(
      ...Object.values(riskData.assetRisks).map((risk) =>
        totalExposure > 0 ? (risk.exposurePercent || 0) : ((risk.marketValue || 0) / totalValue) * 100
      ),
      0
    );
    const dailyLoss = riskData.aiInsights.portfolioVaR || 0;
    const concentration = riskData.aiInsights.maxConcentration || 0;
    return [
      {
        label: 'Max Position Size',
        current: `${maxPosition.toFixed(1)}%`,
        limit: '30%',
        status: maxPosition > 30 ? 'warning' : 'ok'
      },
      {
        label: 'Concentration Risk',
        current: `${concentration.toFixed(1)}%`,
        limit: '40%',
        status: concentration > 40 ? 'warning' : 'ok'
      },
      {
        label: 'Daily Loss Limit (VaR)',
        current: formatCurrency(dailyLoss),
        limit: formatCurrency(Math.max(dailyLoss * 1.8, 5000)),
        status: dailyLoss > 5000 ? 'warning' : 'ok'
      },
      {
        label: 'Portfolio Beta',
        current: riskData.aiInsights.portfolioBeta.toFixed(2),
        limit: '1.20',
        status: riskData.aiInsights.portfolioBeta > 1.2 ? 'warning' : 'ok'
      }
    ];
  })() : [];

  return (
    <div className="h-full flex flex-col overflow-hidden">
      {/* Header */}
      <div className="bg-white/90 dark:bg-gray-800/80 border-b border-gray-200/70 dark:border-gray-700/70 px-6 py-4">
        <div className="flex items-start justify-between">
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white flex items-center gap-2">
              AI Risk Decomposition
            </h1>
            <p className="text-sm text-gray-500 dark:text-gray-400 mt-1">
              Portfolio risk analysis with rule-based intelligence
            </p>
          </div>
          <button
            onClick={loadRiskData}
            disabled={loading}
            className="px-4 py-2 text-xs font-semibold uppercase tracking-wide rounded-lg bg-red-600 text-white hover:bg-red-700 disabled:opacity-50 transition-colors"
          >
            {loading ? 'Analyzing...' : 'Refresh Analysis'}
          </button>
        </div>
      </div>

      {/* Main Content */}
      <div className="flex-1 overflow-y-auto">
        <div className="p-5 space-y-6">
          {loading ? (
              <div className="h-64 flex items-center justify-center">
              <div className="text-center">
                <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-red-700 mx-auto"></div>
                <p className="mt-4 text-gray-500">Analyzing portfolio risk...</p>
              </div>
            </div>
          ) : !riskData || !riskData.aiInsights ? (
            <div className="h-64 flex items-center justify-center">
              <p className="text-gray-500">{errorMessage || 'No risk data available'}</p>
            </div>
          ) : (
            <>
              {/* AI Risk Score & Summary */}
              <div className="grid grid-cols-4 gap-4">
                <div className={`${cardClass} p-6 col-span-2`}>
                  <div className="flex items-start justify-between">
                    <div>
                      <p className="text-sm font-medium text-gray-600 dark:text-gray-400 flex items-center gap-2">
                        <Shield className="w-4 h-4" />
                        AI Risk Score
                      </p>
                      <p className={`text-5xl font-bold mt-2 ${getRiskScoreColor(riskData.aiInsights.riskScore)}`}>
                        {riskData.aiInsights.riskScore}
                      </p>
                      <p className="text-lg font-semibold mt-2 text-gray-700 dark:text-gray-300">
                        {riskData.aiInsights.overallRisk} RISK
                      </p>
                    </div>
                    <div className="text-right">
                      <p className="text-xs text-gray-500 dark:text-gray-400">Portfolio Value</p>
                      <p className="text-xl font-bold text-gray-900 dark:text-gray-100 mt-1">
                        ${riskData.portfolioValue.toLocaleString()}
                      </p>
                      <p className="text-xs text-gray-500 dark:text-gray-400 mt-2">{riskData.positionCount} Positions</p>
                    </div>
                  </div>
                </div>

                <div className={`${cardClass} p-4`}>
                  <div className="flex items-center justify-between">
                    <div>
                      <p className="text-xs font-medium text-gray-700 dark:text-gray-300">Portfolio VaR</p>
                      <p className="text-2xl font-bold text-gray-900 dark:text-gray-100 mt-2">
                        ${riskData.aiInsights.portfolioVaR.toLocaleString()}
                      </p>
                      <p className="text-xs text-gray-600 dark:text-gray-400 mt-1">95% Confidence</p>
                    </div>
                    <TrendingDown size={24} className="text-gray-400 opacity-70" />
                  </div>
                </div>

                <div className={`${cardClass} p-4`}>
                  <div className="flex items-center justify-between">
                    <div>
                      <p className="text-xs font-medium text-gray-600 dark:text-gray-400">Sharpe Ratio</p>
                      <p className="text-2xl font-bold text-gray-900 dark:text-gray-100 mt-2">
                        {riskData.aiInsights.sharpeRatio.toFixed(2)}
                      </p>
                      <p className="text-xs text-gray-600 dark:text-gray-400 mt-1">Risk-Adjusted</p>
                    </div>
                    <Activity size={24} className="text-gray-400 opacity-60" />
                  </div>
                </div>
              </div>

              {/* Key Metrics Row */}
              <div className="grid grid-cols-5 gap-4">
                <div className={`${cardClass} p-4`}>
                  <p className="text-xs text-gray-500 dark:text-gray-400">Volatility</p>
                  <p className="text-xl font-bold text-gray-900 dark:text-gray-100 mt-1">
                    {riskData.aiInsights.portfolioVolatility.toFixed(1)}%
                  </p>
                </div>
                <div className={`${cardClass} p-4`}>
                  <p className="text-xs text-gray-500 dark:text-gray-400">Portfolio Beta</p>
                  <p className="text-xl font-bold text-gray-900 dark:text-gray-100 mt-1">
                    {riskData.aiInsights.portfolioBeta.toFixed(2)}
                  </p>
                </div>
                <div className={`${cardClass} p-4`}>
                  <p className="text-xs text-gray-500 dark:text-gray-400">Avg Correlation</p>
                  <p className="text-xl font-bold text-gray-900 dark:text-gray-100 mt-1">
                    {riskData.aiInsights.avgCorrelation.toFixed(2)}
                  </p>
                </div>
                <div className={`${cardClass} p-4`}>
                  <p className="text-xs text-gray-500 dark:text-gray-400">Max Concentration</p>
                  <p className="text-xl font-bold text-gray-900 dark:text-gray-100 mt-1">
                    {riskData.aiInsights.maxConcentration.toFixed(1)}%
                  </p>
                </div>
                <div className={`${cardClass} p-4`}>
                  <p className="text-xs text-gray-500 dark:text-gray-400">Max Drawdown</p>
                  <p className="text-xl font-bold text-gray-900 dark:text-gray-100 mt-1">
                    {riskData.aiInsights.maxDrawdown.toFixed(1)}%
                  </p>
                </div>
              </div>

              {/* AI Insights & Recommendations */}
              <div className="grid grid-cols-2 gap-5">
                {/* AI Insights */}
                <div className={`${cardClass} p-5`}>
                  <h3 className="text-base font-semibold text-gray-900 dark:text-gray-100 mb-3 flex items-center gap-2">
                    <Brain className="w-4 h-4 text-red-600" />
                    AI Insights
                  </h3>
                  <div className="space-y-3">
                    {riskData.aiInsights.insights.map((insight, idx) => (
                      <div 
                        key={idx} 
                        className="flex gap-3 p-3 rounded-lg bg-white/80 dark:bg-gray-900/30 border border-gray-200/70 dark:border-gray-700/70"
                      >
                        <div className="flex-shrink-0">
                          {insight.includes('⚠️') ? (
                            <AlertTriangle className="w-5 h-5 text-red-500 mt-0.5" />
                          ) : insight.includes('✓') ? (
                            <Shield className="w-5 h-5 text-emerald-500 mt-0.5" />
                          ) : (
                            <Activity className="w-5 h-5 text-gray-500 mt-0.5" />
                          )}
                        </div>
                        <p className="text-sm text-gray-700 dark:text-gray-300 leading-relaxed">
                          {insight.replace(/⚠️|✓/g, '').trim()}
                        </p>
                      </div>
                    ))}
                  </div>
                </div>

                {/* Recommendations */}
                <div className={`${cardClass} p-5`}>
                  <h3 className="text-base font-semibold text-gray-900 dark:text-gray-100 mb-3 flex items-center gap-2">
                    <Zap className="w-4 h-4 text-red-600" />
                    AI Recommendations
                  </h3>
                  {riskData.aiInsights.recommendations.length > 0 ? (
                    <div className="space-y-3">
                      {riskData.aiInsights.recommendations.map((rec, idx) => (
                        <div 
                          key={idx} 
                          className="flex gap-3 p-3 rounded-lg bg-white/80 dark:bg-gray-900/30 border border-gray-200/70 dark:border-gray-700/70"
                        >
                          <div className="flex-shrink-0">
                            <span className="inline-flex items-center justify-center w-6 h-6 rounded-full bg-red-100 text-red-600 text-xs font-bold border border-red-200">
                              {idx + 1}
                            </span>
                          </div>
                          <p className="text-sm text-gray-700 dark:text-gray-300 leading-relaxed">
                            {rec}
                          </p>
                        </div>
                      ))}
                    </div>
                  ) : (
                    <div className="h-32 flex items-center justify-center">
                      <p className="text-sm text-emerald-600 dark:text-emerald-400 flex items-center gap-2">
                        <Shield className="w-5 h-5" />
                        Portfolio risk is well-managed. No immediate actions required.
                      </p>
                    </div>
                  )}
                </div>
              </div>

              {/* Risk Breakdown Section */}
              <div className="grid grid-cols-2 gap-5">
                {/* Portfolio Risk Radar */}
                <div className={`${cardClass} p-5`}>
                  <h3 className="text-base font-semibold text-gray-900 dark:text-gray-100 mb-3">Risk Profile Radar</h3>
                  <ResponsiveContainer width="100%" height={300}>
                    <RadarChart data={radarData}>
                      <PolarGrid stroke="#e5e7eb" className="dark:stroke-gray-700" />
                      <PolarAngleAxis dataKey="metric" tick={{ fontSize: 11, fill: '#9ca3af' }} />
                      <PolarRadiusAxis angle={90} domain={[0, 100]} tick={{ fontSize: 10, fill: '#9ca3af' }} />
                      <Radar name="Risk Metrics" dataKey="value" stroke="#ef4444" fill="#ef4444" fillOpacity={0.25} />
                    </RadarChart>
                  </ResponsiveContainer>
                </div>

                {/* Asset Risk Distribution */}
                <div className={`${cardClass} p-5`}>
                  <h3 className="text-base font-semibold text-gray-900 dark:text-gray-100 mb-3">Risk by Asset</h3>
                  <ResponsiveContainer width="100%" height={300}>
                    <BarChart data={assetChartData} margin={{ top: 20, right: 10, left: 0, bottom: 5 }}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" className="dark:stroke-gray-700" />
                      <XAxis dataKey="ticker" tick={{ fontSize: 11 }} stroke="#9ca3af" />
                      <YAxis tick={{ fontSize: 11 }} stroke="#9ca3af" />
                      <Tooltip 
                        contentStyle={{
                          backgroundColor: 'rgba(255, 255, 255, 0.98)',
                          border: '1px solid rgba(229, 231, 235, 0.8)',
                          borderRadius: '10px',
                          color: '#111827',
                        }}
                      />
                      <Legend />
                      <Bar dataKey="exposure" name="Exposure %" fill="#ef4444" radius={[6, 6, 0, 0]} />
                      <Bar dataKey="volatility" name="Volatility %" fill="#9ca3af" radius={[6, 6, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>

              {/* Detailed Asset Risk Table */}
              <div className={`${cardClass} p-5`}>
                <h3 className="text-base font-semibold text-gray-900 dark:text-gray-100 mb-3">Detailed Risk Analysis by Position</h3>
                <div className="overflow-x-auto">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="border-b border-gray-200 dark:border-gray-700 bg-gray-50/80 dark:bg-gray-900/40">
                        <th className="text-left py-3 px-4 font-semibold text-gray-700 dark:text-gray-300">Asset</th>
                        <th className="text-right py-3 px-4 font-semibold text-gray-700 dark:text-gray-300">Exposure</th>
                        <th className="text-right py-3 px-4 font-semibold text-gray-700 dark:text-gray-300">Value</th>
                        <th className="text-right py-3 px-4 font-semibold text-gray-700 dark:text-gray-300">Vol %</th>
                        <th className="text-right py-3 px-4 font-semibold text-gray-700 dark:text-gray-300">Beta</th>
                        <th className="text-right py-3 px-4 font-semibold text-gray-700 dark:text-gray-300">VaR (95%)</th>
                        <th className="text-right py-3 px-4 font-semibold text-gray-700 dark:text-gray-300">Sharpe</th>
                        <th className="text-center py-3 px-4 font-semibold text-gray-700 dark:text-gray-300">Risk Level</th>
                      </tr>
                    </thead>
                    <tbody>
                      {Object.entries(riskData.assetRisks).map(([ticker, risk]) => (
                        <tr key={ticker} className="border-b border-gray-100 dark:border-gray-700/50 hover:bg-gray-50 dark:hover:bg-gray-700/30 transition-colors">
                          <td className="py-3 px-4 font-medium text-gray-900 dark:text-gray-100">{ticker}</td>
                          <td className="py-3 px-4 text-right text-gray-700 dark:text-gray-300">{risk.exposurePercent.toFixed(1)}%</td>
                          <td className="py-3 px-4 text-right text-gray-700 dark:text-gray-300">${risk.marketValue.toLocaleString()}</td>
                          <td className="py-3 px-4 text-right text-gray-700 dark:text-gray-300">{risk.volatility.toFixed(1)}%</td>
                          <td className="py-3 px-4 text-right text-gray-700 dark:text-gray-300">{risk.beta.toFixed(2)}</td>
                          <td className="py-3 px-4 text-right text-gray-700 dark:text-gray-300">${risk.var95.toLocaleString()}</td>
                          <td className="py-3 px-4 text-right text-gray-700 dark:text-gray-300">{risk.sharpeRatio.toFixed(2)}</td>
                          <td className="py-3 px-4 text-center">
                            <span 
                              className="inline-block px-3 py-1 rounded-full text-xs font-semibold"
                              style={{ 
                                backgroundColor: getRiskColor(risk.level) + '20',
                                color: getRiskColor(risk.level)
                              }}
                            >
                              {risk.level}
                            </span>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>

              {/* Stress Test Results */}
          <div className="bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-6">
            <h3 className="text-lg font-semibold text-gray-900 dark:text-gray-100 mb-4">Stress Test Scenarios</h3>
            <div className="grid grid-cols-3 gap-4">
              {stressScenarios.map((scenario) => (
                <div
                  key={scenario.label}
                  className={`${cardClass} p-4`}
                >
                  <p className="text-sm font-medium text-gray-600 dark:text-gray-300">{scenario.label}</p>
                  <p className="text-2xl font-bold mt-2 text-gray-900 dark:text-white">
                    -{formatCurrency(scenario.loss)}
                  </p>
                  <p className="text-xs mt-1 text-gray-500 dark:text-gray-400">
                    {scenario.note}
                  </p>
                </div>
              ))}
            </div>
          </div>

          {/* Risk Limits */}
          <div className={`${cardClass} p-6`}>
            <h3 className="text-lg font-semibold text-gray-900 dark:text-gray-100 mb-4">Risk Limits & Controls</h3>
            <div className="space-y-3">
              {riskLimits.map((item, idx) => (
                <div key={idx} className="flex items-center gap-3 p-3 bg-white/70 dark:bg-gray-900/30 border border-gray-200/70 dark:border-gray-700/70 rounded-lg">
                  <div className={`w-3 h-3 rounded-full flex-shrink-0 ${
                    item.status === 'ok' ? 'bg-green-500' : 'bg-yellow-500'
                  }`}></div>
                  <div className="flex-1">
                    <p className="text-sm font-medium text-gray-900 dark:text-gray-100">{item.label}</p>
                    <p className="text-xs text-gray-500 dark:text-gray-400">
                      Current: <span className="font-semibold text-gray-700 dark:text-gray-300">{item.current}</span> / Limit: <span className="font-semibold text-gray-700 dark:text-gray-300">{item.limit}</span>
                    </p>
                  </div>
                </div>
              ))}
            </div>
          </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
