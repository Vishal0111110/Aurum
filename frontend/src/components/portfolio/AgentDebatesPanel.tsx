import { useState, useEffect } from 'react';
import { apiClient } from '@/api/client';

interface AgentDebate {
  agentName: string;
  agentRole: string;
  avatar: string;
  position: string;
  argument: string;
  keyInsight: string;
  recommendation: string;
  confidence: number;
  supportingEvidence: string[];
  timestamp: string;
}

interface AgentDebatesData {
  debates: AgentDebate[];
  consensusSummary: string;
  generatedAt: string;
}

export default function AgentDebatesPanel() {
  const [debates, setDebates] = useState<AgentDebate[]>([]);
  const [consensusSummary, setConsensusSummary] = useState<string>('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchAgentDebates();
    // Refresh debates every 30 seconds
    const interval = setInterval(fetchAgentDebates, 30000);
    return () => clearInterval(interval);
  }, []);

  const fetchAgentDebates = async () => {
    try {
      setLoading(true);
      const data: AgentDebatesData = await apiClient.getAgentDebates();
      setDebates(data.debates || []);
      setConsensusSummary(data.consensusSummary || '');
      setError(null);
    } catch (err) {
      console.error('Failed to fetch agent debates:', err);
      setError('Failed to load agent debates');
    } finally {
      setLoading(false);
    }
  };

  const getPositionColor = (position: string) => {
    switch (position.toUpperCase()) {
      case 'BULLISH': return 'text-green-400 bg-green-500/10 border-green-500/20';
      case 'BEARISH': return 'text-red-400 bg-red-500/10 border-red-500/20';
      case 'NEUTRAL': return 'text-gray-400 bg-gray-500/10 border-gray-500/20';
      case 'CAUTIOUS': return 'text-yellow-400 bg-yellow-500/10 border-yellow-500/20';
      case 'SKEPTICAL': return 'text-orange-400 bg-orange-500/10 border-orange-500/20';
      default: return 'text-gray-400 bg-gray-500/10 border-gray-500/20';
    }
  };

  const getConfidenceColor = (confidence: number) => {
    if (confidence >= 80) return 'text-green-400';
    if (confidence >= 60) return 'text-yellow-400';
    return 'text-red-400';
  };

  if (loading) {
    return (
      <div className="h-full flex flex-col">
        <div className="p-4 border-b border-gray-200 dark:border-gray-700">
          <h3 className="text-lg font-semibold">AI Agent Debate</h3>
        </div>
        <div className="flex-1 flex items-center justify-center">
          <div className="text-gray-500">Loading agent debates...</div>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="h-full flex flex-col">
        <div className="p-4 border-b border-gray-200 dark:border-gray-700">
          <h3 className="text-lg font-semibold">AI Agent Debate</h3>
        </div>
        <div className="flex-1 flex items-center justify-center">
          <div className="text-red-500 text-center">
            <div className="text-sm">{error}</div>
            <button
              onClick={fetchAgentDebates}
              className="mt-2 text-xs text-blue-500 hover:text-blue-600"
            >
              Retry
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="h-full flex flex-col overflow-hidden">
      <div className="p-4 border-b border-gray-200 dark:border-gray-700">
        <div className="flex items-center justify-between">
          <h3 className="text-lg font-semibold">AI Agent Debate</h3>
          <button
            onClick={fetchAgentDebates}
            className="text-xs text-blue-600 hover:text-blue-700"
            disabled={loading}
          >
            {loading ? '...' : '🔄'}
          </button>
        </div>
      </div>

      <div className="flex-1 overflow-auto custom-scrollbar">
        {/* Consensus Summary */}
        {consensusSummary && (
          <div className="p-4 border-b border-gray-200 dark:border-gray-700 bg-gradient-to-r from-blue-500/5 to-purple-500/5">
            <div className="flex items-start gap-3">
              <div className="text-2xl">🤝</div>
              <div className="flex-1">
                <div className="text-sm font-medium text-gray-700 dark:text-gray-300 mb-1">
                  Consensus View
                </div>
                <p className="text-sm text-gray-600 dark:text-gray-400">
                  {consensusSummary}
                </p>
              </div>
            </div>
          </div>
        )}

        {/* Agent Debates */}
        <div className="p-4 space-y-4">
          {debates.length === 0 ? (
            <div className="text-center text-gray-500 py-8">
              No agent debates available
            </div>
          ) : (
            debates.map((debate, index) => (
              <div
                key={index}
                className="bg-white dark:bg-gray-800 rounded-lg border border-gray-200 dark:border-gray-700 p-4 hover:shadow-md transition-shadow"
              >
                {/* Agent Header */}
                <div className="flex items-start gap-3 mb-3">
                  <div className="text-2xl">{debate.avatar}</div>
                  <div className="flex-1">
                    <div className="flex items-center gap-2 mb-1">
                      <span className="font-semibold text-gray-900 dark:text-white">
                        {debate.agentName}
                      </span>
                      <span className={`px-2 py-0.5 rounded-full text-xs font-medium border ${getPositionColor(debate.position)}`}>
                        {debate.position}
                      </span>
                    </div>
                    <div className="text-xs text-gray-500 dark:text-gray-400">
                      {debate.agentRole}
                    </div>
                  </div>
                  <div className="text-right">
                    <div className={`text-sm font-medium ${getConfidenceColor(debate.confidence)}`}>
                      {debate.confidence}% confident
                    </div>
                  </div>
                </div>

                {/* Key Insight */}
                <div className="mb-3 p-3 bg-gray-50 dark:bg-gray-700/50 rounded-lg">
                  <div className="text-xs font-medium text-gray-600 dark:text-gray-400 mb-1">
                    Key Insight
                  </div>
                  <p className="text-sm text-gray-800 dark:text-gray-200">
                    {debate.keyInsight}
                  </p>
                </div>

                {/* Argument */}
                <div className="mb-3">
                  <p className="text-sm text-gray-700 dark:text-gray-300 leading-relaxed">
                    {debate.argument}
                  </p>
                </div>

                {/* Recommendation */}
                {debate.recommendation && (
                  <div className="mb-3 p-3 bg-blue-50 dark:bg-blue-900/20 rounded-lg border-l-4 border-blue-500">
                    <div className="text-xs font-medium text-blue-600 dark:text-blue-400 mb-1">
                      Recommendation
                    </div>
                    <p className="text-sm text-blue-800 dark:text-blue-200">
                      {debate.recommendation}
                    </p>
                  </div>
                )}

                {/* Supporting Evidence */}
                {debate.supportingEvidence && debate.supportingEvidence.length > 0 && (
                  <div className="mb-3">
                    <div className="text-xs font-medium text-gray-600 dark:text-gray-400 mb-2">
                      Supporting Evidence
                    </div>
                    <div className="flex flex-wrap gap-1">
                      {debate.supportingEvidence.map((evidence, idx) => (
                        <span
                          key={idx}
                          className="px-2 py-1 bg-gray-100 dark:bg-gray-700 text-xs text-gray-600 dark:text-gray-400 rounded-full"
                        >
                          {evidence}
                        </span>
                      ))}
                    </div>
                  </div>
                )}

                {/* Timestamp */}
                <div className="text-xs text-gray-400 dark:text-gray-500 text-right">
                  {new Date(debate.timestamp).toLocaleTimeString()}
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}