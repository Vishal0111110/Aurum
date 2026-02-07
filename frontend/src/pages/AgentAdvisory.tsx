import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { apiClient } from '../api/client';

interface ComprehensiveInsights {
  portfolioOverview: {
    totalValue: number;
    totalPnL: number;
    totalPnLPercentage: number;
    positionCount: number;
    marketSentiment: string;
    aiOverview: string;
  };
  riskAnalysis: {
    riskLevel: string;
    portfolioVolatility: number;
    maxDrawdown: number;
    riskFactors: string[];
    aiInsight: string;
  };
  behavioralAnalysis: {
    emotionalState: string;
    winningPositions: number;
    losingPositions: number;
    avgWinPercentage: number;
    avgLossPercentage: number;
    aiInsight: string;
  };
  alphaAnalysis: {
    momentumPlays: Array<{
      ticker: string;
      momentum: number;
      signal: string;
    }>;
    technicalPatterns: string[];
    marketPhase: string;
    aiInsight: string;
  };
  contrarian: {
    warnings: string[];
    opportunities: string[];
    aiInsight: string;
  };
  recommendations: Array<{
    action: string;
    ticker: string;
    reason: string;
    priority: string;
    agent: string;
  }>;
}

export default function AgentAdvisory() {
  const navigate = useNavigate();
  const [insights, setInsights] = useState<ComprehensiveInsights | null>(null);
  const [loading, setLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [loadMessage, setLoadMessage] = useState<string | null>(null);
  const cacheKey = 'aurum_agent_advisory_cache';

  const fallbackInsights: ComprehensiveInsights = {
    portfolioOverview: {
      totalValue: 0,
      totalPnL: 0,
      totalPnLPercentage: 0,
      positionCount: 0,
      marketSentiment: 'NEUTRAL',
      aiOverview: 'Live insights are delayed. Showing baseline placeholders until data is available.'
    },
    riskAnalysis: {
      riskLevel: 'UNKNOWN',
      portfolioVolatility: 0,
      maxDrawdown: 0,
      riskFactors: [],
      aiInsight: 'Risk data is still loading. Please refresh in a moment.'
    },
    behavioralAnalysis: {
      emotionalState: 'NEUTRAL',
      winningPositions: 0,
      losingPositions: 0,
      avgWinPercentage: 0,
      avgLossPercentage: 0,
      aiInsight: 'Behavioral insights will appear once data is available.'
    },
    alphaAnalysis: {
      momentumPlays: [],
      technicalPatterns: [],
      marketPhase: 'UNKNOWN',
      aiInsight: 'Alpha signals are loading.'
    },
    contrarian: {
      warnings: [],
      opportunities: [],
      aiInsight: 'Contrarian signals are loading.'
    },
    recommendations: []
  };

  useEffect(() => {
    const cachedRaw = localStorage.getItem(cacheKey);
    if (cachedRaw) {
      try {
        const cached = JSON.parse(cachedRaw) as ComprehensiveInsights;
        setInsights(cached);
        setLoading(false);
      } catch {
        // ignore cache parse errors
      }
    }
    fetchInsights();
    const interval = setInterval(fetchInsights, 15000); // Refresh every 15 seconds
    return () => clearInterval(interval);
  }, []);

  const fetchInsights = async () => {
    const shouldBlock = !insights;
    if (shouldBlock) {
      setLoading(true);
      setLoadMessage(null);
    } else {
      setIsRefreshing(true);
    }

    try {
      const timeout = new Promise<ComprehensiveInsights>((_, reject) =>
        setTimeout(() => reject(new Error('timeout')), 8000)
      );
      const data = await Promise.race([
        apiClient.getComprehensiveInsights(),
        timeout
      ]) as ComprehensiveInsights;
      setInsights(data);
      localStorage.setItem(cacheKey, JSON.stringify(data));
    } catch (error: any) {
      console.error('Failed to fetch insights:', error);
      if (shouldBlock) {
        setLoadMessage('Insights are taking longer than usual. Showing latest available data.');
        setInsights((prev) => prev || fallbackInsights);
        setLoading(false);
      }
    } finally {
      setLoading(false);
      setIsRefreshing(false);
    }
  };

  const getRiskLevelColor = (level: string) => {
    switch (level) {
      case 'LOW': return 'text-green-400';
      case 'MEDIUM': return 'text-gray-500';
      case 'HIGH': return 'text-orange-400';
      case 'CRITICAL': return 'text-red-400';
      default: return 'text-gray-400';
    }
  };

  const getEmotionalStateColor = (state: string) => {
    switch (state) {
      case 'EUPHORIC': return 'text-purple-600';
      case 'CONFIDENT': return 'text-green-400';
      case 'NEUTRAL': return 'text-gray-400';
      case 'CAUTIOUS': return 'text-gray-500';
      case 'FEARFUL': return 'text-red-400';
      default: return 'text-gray-400';
    }
  };

  const getSignalColor = (signal: string) => {
    switch (signal) {
      case 'STRONG_BUY': return 'text-green-500 font-bold';
      case 'BUY': return 'text-green-400';
      case 'HOLD': return 'text-gray-400';
      case 'SELL': return 'text-red-400';
      case 'STRONG_SELL': return 'text-red-500 font-bold';
      default: return 'text-gray-400';
    }
  };

  const getPriorityColor = (priority: string) => {
    switch (priority) {
      case 'HIGH': return 'bg-red-500/20 text-red-300 border-red-500/50';
      case 'MEDIUM': return 'bg-gray-100/80 text-gray-600 border-gray-200/70 dark:bg-gray-900/40 dark:text-gray-300 dark:border-gray-700/60';
      case 'LOW': return 'bg-blue-500/20 text-blue-300 border-blue-500/50';
      default: return 'bg-gray-500/20 text-gray-300 border-gray-500/50';
    }
  };

  if (loading && !insights) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <div className="h-12 w-12 rounded-full border-2 border-gray-200 dark:border-gray-700 border-t-red-500 animate-spin" />
          <div className="text-gray-500 text-sm">Loading insights...</div>
        </div>
      </div>
    );
  }

  if (!insights) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-gray-500">No insights available</div>
      </div>
    );
  }

  const completeness = (() => {
    if (!insights) return 0;
    let score = 0;
    if (insights.portfolioOverview) score += 20;
    if (insights.riskAnalysis) score += 20;
    if (insights.behavioralAnalysis) score += 20;
    if (insights.alphaAnalysis) score += 20;
    if (insights.contrarian) score += 10;
    if (insights.recommendations && insights.recommendations.length > 0) score += 10;
    return Math.min(100, score);
  })();

  const riskScoreFromLevel = (level: string) => {
    switch (level) {
      case 'LOW': return 82;
      case 'MEDIUM': return 62;
      case 'HIGH': return 38;
      case 'CRITICAL': return 22;
      default: return 55;
    }
  };

  const behavioralScore = Math.min(
    100,
    Math.max(0, 50 + (insights.behavioralAnalysis.winningPositions - insights.behavioralAnalysis.losingPositions) * 4)
  );
  const alphaScore = Math.min(
    100,
    Math.max(0, 55 + (insights.alphaAnalysis.momentumPlays?.length || 0) * 6)
  );
  const contrarianScore = Math.min(
    100,
    Math.max(0, 60 - (insights.contrarian.warnings?.length || 0) * 6)
  );

  const agentCards = [
    {
      name: 'Risk Agent',
      score: riskScoreFromLevel(insights.riskAnalysis.riskLevel),
      insight: insights.riskAnalysis.aiInsight || 'Risk posture stabilizing.',
      details: insights.riskAnalysis.riskFactors?.slice(0, 3).join(' • ') || 'Monitor concentration, volatility, and drawdown thresholds.'
    },
    {
      name: 'Alpha Agent',
      score: alphaScore,
      insight: insights.alphaAnalysis.aiInsight || 'Signal strength improving.',
      details: (insights.alphaAnalysis.technicalPatterns?.slice(0, 2).join(' • ') || 'Momentum and trend signals remain in focus.')
    },
    {
      name: 'Behavioral Agent',
      score: behavioralScore,
      insight: insights.behavioralAnalysis.aiInsight || 'Discipline improving.',
      details: `Win/Loss: ${insights.behavioralAnalysis.winningPositions}/${insights.behavioralAnalysis.losingPositions} • Avg hold ${insights.behavioralAnalysis.avgWinPercentage.toFixed(1)}% / ${insights.behavioralAnalysis.avgLossPercentage.toFixed(1)}%`
    },
    {
      name: "Devil's Advocate",
      score: contrarianScore,
      insight: insights.contrarian.aiInsight || 'Downside scenarios reviewed.',
      details: insights.contrarian.warnings?.slice(0, 2).join(' • ') || 'Stress test downside and validate thesis risks.'
    }
  ];

  return (
    <div className="h-full flex flex-col gap-5 p-5 overflow-auto text-gray-900 dark:text-white">
      {/* Header */}
      <div className="max-w-7xl w-full mx-auto">
        <div className="flex items-start justify-between gap-4">
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white mb-1">Agent Advisory Panel</h1>
            <p className="text-sm text-gray-500 dark:text-gray-400">AI-powered comprehensive portfolio analysis</p>
            {loadMessage && (
              <div className="mt-3 text-xs text-amber-600 dark:text-amber-400">{loadMessage}</div>
            )}
            {isRefreshing && (
              <div className="mt-1 text-[11px] text-gray-400">Refreshing insights…</div>
            )}
          </div>
          <div className="flex items-center gap-3">
            <div className="flex flex-col items-end">
              <span className="text-[11px] uppercase tracking-wide text-gray-400">Insight coverage</span>
              <span className="text-sm font-semibold text-gray-900 dark:text-white">{completeness}%</span>
            </div>
            <div
              className="h-12 w-12 rounded-full grid place-items-center"
              style={{
                background: `conic-gradient(#ef4444 ${completeness}%, rgba(229, 231, 235, 0.8) ${completeness}% 100%)`
              }}
            >
              <div className="h-9 w-9 rounded-full bg-white dark:bg-gray-900 flex items-center justify-center text-[11px] font-semibold text-gray-700 dark:text-gray-200">
                {completeness}%
              </div>
            </div>
          </div>
        </div>
      </div>

      <div className="max-w-7xl w-full mx-auto space-y-5">
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {agentCards.map((card) => (
            <div
              key={card.name}
              className="group bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-4 transition-all hover:border-red-500/40 hover:shadow-sm"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-gray-900 dark:text-white">{card.name}</span>
                <span className="text-[11px] text-gray-500">Score</span>
              </div>
              <div className="mt-2 flex items-end gap-2">
                <span className="text-2xl font-semibold text-gray-900 dark:text-white">{card.score}</span>
                <span className="text-[11px] text-gray-500">/100</span>
              </div>
              <div className="mt-2 h-1.5 w-full rounded-full bg-gray-100 dark:bg-gray-700/40 overflow-hidden">
                <div
                  className="h-full bg-red-500"
                  style={{ width: `${Math.min(100, Math.max(0, card.score))}%` }}
                />
              </div>
              <p className="mt-2 text-[11px] text-gray-500 dark:text-gray-400 line-clamp-2 group-hover:line-clamp-none">
                {card.insight}
              </p>
              <div className="mt-3 hidden group-hover:block text-[11px] text-gray-600 dark:text-gray-300 border-t border-gray-200/70 dark:border-gray-700/60 pt-2">
                <div className="text-[10px] uppercase tracking-wide text-gray-400 mb-1">Details</div>
                <div className="leading-relaxed line-clamp-3 group-hover:line-clamp-none">{card.details}</div>
              </div>
            </div>
          ))}
        </div>

        {/* Portfolio Overview */}
        <div className="bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-5">
          <div className="mb-4">
            <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Portfolio Overview</h2>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-4 gap-4 mb-4">
            <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
              <div className="text-gray-500 dark:text-gray-400 text-sm mb-1">Total Value</div>
              <div className="text-2xl font-bold text-gray-900 dark:text-white">
                ${insights.portfolioOverview.totalValue.toLocaleString()}
              </div>
            </div>
            <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
              <div className="text-gray-500 dark:text-gray-400 text-sm mb-1">Total P/L</div>
              <div className={`text-2xl font-bold ${insights.portfolioOverview.totalPnL >= 0 ? 'text-green-400' : 'text-red-400'}`}>
                ${insights.portfolioOverview.totalPnL.toLocaleString()} ({insights.portfolioOverview.totalPnLPercentage.toFixed(2)}%)
              </div>
            </div>
            <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
              <div className="text-gray-500 dark:text-gray-400 text-sm mb-1">Positions</div>
              <div className="text-2xl font-bold text-gray-900 dark:text-white">{insights.portfolioOverview.positionCount}</div>
            </div>
            <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
              <div className="text-gray-500 dark:text-gray-400 text-sm mb-1">Sentiment</div>
              <div className={`text-2xl font-bold ${insights.portfolioOverview.marketSentiment === 'BULLISH' ? 'text-green-400' : 'text-red-400'}`}>
                {insights.portfolioOverview.marketSentiment}
              </div>
            </div>
          </div>
          <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
            <div className="text-sm text-gray-500 dark:text-gray-400 mb-1">AI Analysis</div>
            <p className="text-gray-700 dark:text-gray-200">{insights.portfolioOverview.aiOverview}</p>
          </div>
        </div>

        {/* Risk Analysis */}
        <div className="bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-5">
          <div className="mb-4">
            <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Risk Management</h2>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4 mb-4">
            <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
              <div className="text-gray-500 dark:text-gray-400 text-sm mb-2">Risk Level</div>
              <div className={`text-3xl font-bold ${getRiskLevelColor(insights.riskAnalysis.riskLevel)}`}>
                {insights.riskAnalysis.riskLevel}
              </div>
            </div>
            <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
              <div className="text-gray-500 dark:text-gray-400 text-sm mb-2">Max Drawdown</div>
              <div className="text-3xl font-bold text-red-400">
                {insights.riskAnalysis.maxDrawdown.toFixed(2)}%
              </div>
            </div>
          </div>
          {insights.riskAnalysis.riskFactors.length > 0 && (
            <div className="mb-4">
                <div className="text-sm text-gray-500 dark:text-gray-400 mb-2">Risk Factors</div>
              <div className="space-y-2">
                {insights.riskAnalysis.riskFactors.map((factor, index) => (
                      <div key={index} className="flex items-start gap-2 text-gray-700 dark:text-gray-200 text-sm">
                      <span className="w-4 h-4 mt-0.5 flex-shrink-0" />
                      <span>{factor}</span>
                    </div>
                  ))}
              </div>
            </div>
          )}
          <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
            <div className="text-sm text-gray-500 dark:text-gray-400 mb-1">🛡️ AI Risk Assessment</div>
            <p className="text-gray-700 dark:text-gray-200">{insights.riskAnalysis.aiInsight}</p>
          </div>
        </div>

        {/* Behavioral & Alpha Analysis */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {/* Behavioral Analysis */}
          <div className="bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-5">
            <div className="mb-4">
                <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Behavioral Psychology</h2>
              </div>
            <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4 mb-4">
              <div className="text-gray-500 dark:text-gray-400 text-sm mb-2">Emotional State</div>
              <div className={`text-2xl font-bold ${getEmotionalStateColor(insights.behavioralAnalysis.emotionalState)}`}>
                {insights.behavioralAnalysis.emotionalState}
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3 mb-4">
              <div className="bg-green-500/10 rounded-lg p-3 border border-green-500/20">
                <div className="text-gray-500 dark:text-gray-400 text-xs mb-1">Winners</div>
                  <div className="text-xl font-bold text-gray-900 dark:text-white">{insights.behavioralAnalysis.winningPositions}</div>
                  <div className="text-gray-700 dark:text-gray-200 text-sm">+{insights.behavioralAnalysis.avgWinPercentage.toFixed(2)}% avg</div>
              </div>
              <div className="bg-red-500/10 rounded-lg p-3 border border-red-500/20">
                <div className="text-gray-500 dark:text-gray-400 text-xs mb-1">Losers</div>
                  <div className="text-xl font-bold text-gray-900 dark:text-white">{insights.behavioralAnalysis.losingPositions}</div>
                  <div className="text-gray-700 dark:text-gray-200 text-sm">{insights.behavioralAnalysis.avgLossPercentage.toFixed(2)}% avg</div>
              </div>
            </div>
            <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
              <div className="text-sm text-gray-500 dark:text-gray-400 mb-1">AI Behavioral Insight</div>
              <p className="text-gray-700 dark:text-gray-200 text-sm">{insights.behavioralAnalysis.aiInsight}</p>
            </div>
          </div>

          {/* Alpha Analysis */}
          <div className="bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-5">
            <div className="mb-4">
                <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Alpha Generation</h2>
              </div>
            <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4 mb-4">
              <div className="text-gray-500 dark:text-gray-400 text-xs mb-2">Momentum Plays</div>
              <div className="space-y-2">
                {insights.alphaAnalysis.momentumPlays.slice(0, 5).map((play, index) => (
                  <div key={index} className="flex items-center justify-between">
                    <span className="text-gray-900 dark:text-white font-mono">{play.ticker}</span>
                    <div className="flex items-center gap-3">
                      <span className={play.momentum >= 0 ? 'text-green-400' : 'text-red-400'}>
                        {play.momentum >= 0 ? '+' : ''}{play.momentum.toFixed(2)}%
                      </span>
                      <span className={`text-xs px-2 py-1 rounded ${getSignalColor(play.signal)}`}>
                        {play.signal.replace('_', ' ')}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            </div>
            <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
              <div className="text-sm text-gray-500 dark:text-gray-400 mb-1">AI Alpha Insight</div>
                <p className="text-gray-700 dark:text-gray-200 text-sm">{insights.alphaAnalysis.aiInsight}</p>
            </div>
          </div>
        </div>

        {/* Contrarian View */}
        <div className="bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-5">
          <div className="mb-4">
            <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Contrarian Perspective</h2>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4 mb-4">
            {insights.contrarian.warnings.length > 0 && (
              <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4 md:col-span-2">
                <div className="text-sm text-gray-500 dark:text-gray-400 font-semibold mb-2">Warnings</div>
                <div className="space-y-2">
                  {insights.contrarian.warnings.map((warning, index) => (
                    <div key={index} className="text-gray-700 dark:text-gray-200 text-sm">{warning}</div>
                  ))}
                </div>
              </div>
            )}
            {insights.contrarian.opportunities.length > 0 && (
              <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
                <div className="text-sm text-gray-500 dark:text-gray-400 font-semibold mb-2">💡 Opportunities</div>
                <div className="space-y-2">
                  {insights.contrarian.opportunities.map((opp, index) => (
                    <div key={index} className="text-gray-700 dark:text-gray-200 text-sm">{opp}</div>
                  ))}
                </div>
              </div>
            )}
          </div>
          <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
            <div className="text-sm text-gray-500 dark:text-gray-400 mb-1">AI Contrarian View</div>
              <p className="text-gray-700 dark:text-gray-200">{insights.contrarian.aiInsight}</p>
          </div>
        </div>

        {/* Actionable Recommendations */}
        {insights.recommendations.length > 0 && (
          <div className="bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-5">
            <h2 className="text-xl font-semibold text-gray-900 dark:text-white mb-4">Actionable Recommendations</h2>
            <div className="space-y-3">
              {insights.recommendations.map((rec, index) => (
                <div
                  key={index}
                  className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4 hover:border-red-500/30 transition-colors"
                >
                  <div className="flex items-start justify-between gap-4">
                    <div className="flex-1">
                      <div className="flex items-center gap-3 mb-2">
                        <span className={`px-3 py-1 rounded-full text-xs font-semibold border ${getPriorityColor(rec.priority)}`}>
                          {rec.priority}
                        </span>
                        <span className="text-gray-500 dark:text-gray-400 text-sm">by {rec.agent}</span>
                      </div>
                      <div className="flex items-center gap-3 mb-2">
                        <span className="text-gray-900 dark:text-white font-mono font-bold">{rec.ticker}</span>
                        <span className={`px-2 py-1 rounded text-xs font-semibold ${
                          rec.action === 'BUY' || rec.action === 'INCREASE' ? 'bg-green-500/20 text-green-300' :
                          rec.action === 'SELL' || rec.action === 'REDUCE' ? 'bg-red-500/20 text-red-300' :
                          'bg-gray-500/20 text-gray-300'
                        }`}>
                          {rec.action}
                        </span>
                      </div>
                      <p className="text-gray-700 dark:text-gray-200 text-sm">{rec.reason}</p>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
