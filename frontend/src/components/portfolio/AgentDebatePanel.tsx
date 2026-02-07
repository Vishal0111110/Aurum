import { useState, useEffect } from 'react';
import { apiClient } from '@/api/client';
import { TrendingUp, TrendingDown, ChevronDown, ChevronUp } from 'lucide-react';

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

export default function AgentDebatePanel() {
  const [debates, setDebates] = useState<AgentDebatesData | null>(null);
  const [loading, setLoading] = useState(true);
  const [expandedAgents, setExpandedAgents] = useState<Set<string>>(new Set());
  const [consensusExpanded, setConsensusExpanded] = useState(false);

  useEffect(() => {
    fetchAgentDebates();
    const interval = setInterval(fetchAgentDebates, 60000);
    return () => clearInterval(interval);
  }, []);

  const fetchAgentDebates = async () => {
    try {
      const data = await apiClient.getAgentDebates();
      setDebates(data);
    } catch (error) {
      console.error('Failed to fetch agent debates:', error);
    } finally {
      setLoading(false);
    }
  };

  const toggleAgent = (agentName: string) => {
    setExpandedAgents(prev => {
      const next = new Set(prev);
      if (next.has(agentName)) {
        next.delete(agentName);
      } else {
        next.add(agentName);
      }
      return next;
    });
  };

  const getPositionIcon = (position: string) => {
    if (position === 'BULLISH') return <TrendingUp className="w-3 h-3 text-emerald-500" />;
    if (position === 'BEARISH') return <TrendingDown className="w-3 h-3 text-red-500" />;
    return null;
  };

  const getPositionBadge = (position: string) => {
    switch (position) {
      case 'BULLISH':
        return 'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-500/10 dark:text-emerald-300 dark:border-emerald-500/30';
      case 'BEARISH':
        return 'bg-red-50 text-red-700 border-red-200 dark:bg-red-500/10 dark:text-red-300 dark:border-red-500/30';
      default:
        return 'bg-gray-100 text-gray-600 border-gray-200 dark:bg-gray-700/40 dark:text-gray-300 dark:border-gray-600/40';
    }
  };

  if (loading) {
    return (
      <div className="h-full flex items-center justify-center p-4">
        <div className="text-xs text-gray-500">Loading debates...</div>
      </div>
    );
  }

  if (!debates?.debates?.length) {
    return (
      <div className="h-full flex items-center justify-center p-4">
        <div className="text-xs text-gray-500 text-center">No debates available</div>
      </div>
    );
  }

  return (
    <div className="h-full flex flex-col bg-transparent overflow-hidden">
      {/* Scrollable Content */}
      <div className="flex-1 overflow-y-auto custom-scrollbar">
        {/* Consensus Summary */}
        <button
          onClick={() => setConsensusExpanded(!consensusExpanded)}
          className="w-full px-3 py-2.5 border-b border-gray-200/70 dark:border-gray-700/60 bg-white/70 dark:bg-gray-900/40 text-left hover:bg-gray-50/70 dark:hover:bg-gray-800/40 transition-colors"
        >
          <div className="flex items-start justify-between gap-2">
            <div className="flex-1 min-w-0">
              <div className="text-xs font-semibold text-gray-900 dark:text-gray-100 mb-0.5">
                Consensus
              </div>
              <div className="text-xs text-gray-600 dark:text-gray-300 leading-snug break-words">
                {consensusExpanded ? (
                  debates.consensusSummary
                ) : (
                  <span className="line-clamp-1">{debates.consensusSummary}</span>
                )}
              </div>
            </div>
            <div className="flex-shrink-0 mt-0.5">
              {consensusExpanded ? (
                <ChevronUp className="w-3 h-3 text-gray-500 dark:text-gray-400" />
              ) : (
                <ChevronDown className="w-3 h-3 text-gray-500 dark:text-gray-400" />
              )}
            </div>
          </div>
        </button>

        {/* Debates */}
        <div className="divide-y divide-gray-200/70 dark:divide-gray-700/60">
          {debates.debates.slice(0, 6).map((debate) => {
            const isExpanded = expandedAgents.has(debate.agentName);
            
            return (
              <button
                key={debate.agentName}
                onClick={() => toggleAgent(debate.agentName)}
                className="w-full px-3 py-2 text-left hover:bg-white/70 dark:hover:bg-gray-800/30 transition-colors text-xs"
              >
                {/* Header - Always Visible */}
                <div className="flex items-start justify-between gap-2 mb-1">
                  <div className="flex items-center gap-1.5 flex-1 min-w-0">
                    <div className="w-2 h-2 rounded-full bg-red-500 flex-shrink-0" />
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2 mb-0.5">
                        <span className="text-xs font-semibold text-gray-900 dark:text-white truncate">
                          {debate.agentName}
                        </span>
                        {getPositionIcon(debate.position)}
                        <span className={`text-[10px] font-semibold uppercase tracking-wide px-2 py-0.5 rounded-full border ${getPositionBadge(debate.position)}`}>
                          {debate.position}
                        </span>
                      </div>
                      <div className="flex items-center gap-2">
                        <div className="text-xs text-gray-500 dark:text-gray-400">
                          {debate.confidence}% confident
                        </div>
                        <div className="flex-1 h-1.5 bg-gray-100 dark:bg-gray-700/40 rounded-full overflow-hidden">
                          <div
                            className="h-full bg-red-500"
                            style={{ width: `${Math.min(100, Math.max(0, debate.confidence))}%` }}
                          />
                        </div>
                      </div>
                    </div>
                  </div>
                  <div className="flex-shrink-0">
                    {isExpanded ? (
                      <ChevronUp className="w-3 h-3 text-gray-400" />
                    ) : (
                      <ChevronDown className="w-3 h-3 text-gray-400" />
                    )}
                  </div>
                </div>

                {/* Key Insight - Always Visible */}
                <div className="text-xs text-gray-700 dark:text-gray-300 leading-snug break-words line-clamp-1">
                  {debate.keyInsight}
                </div>

                {/* Expandable Details */}
                {isExpanded && (
                  <div className="mt-2 pt-2 border-t border-gray-200 dark:border-gray-700 space-y-1.5 text-xs">
                    {/* Full Argument */}
                    <div>
                      <div className="font-medium text-gray-700 dark:text-gray-300 mb-0.5">
                        Analysis
                      </div>
                      <p className="text-gray-600 dark:text-gray-400 leading-snug break-words line-clamp-2">
                        {debate.argument}
                      </p>
                    </div>

                    {/* Recommendation */}
                    <div>
                      <div className="font-medium text-gray-700 dark:text-gray-300 mb-0.5">
                        Action
                      </div>
                      <p className="text-gray-700 dark:text-gray-200 font-medium break-words line-clamp-1">
                        {debate.recommendation}
                      </p>
                    </div>

                    {/* Evidence */}
                    {debate.supportingEvidence?.length > 0 && (
                      <div>
                        <div className="font-medium text-gray-700 dark:text-gray-300 mb-0.5">
                          Evidence
                        </div>
                        <div className="flex flex-wrap gap-0.5">
                          {debate.supportingEvidence.slice(0, 2).map((evidence, idx) => (
                            <span
                              key={idx}
                              className="px-1.5 py-0.5 bg-gray-100 dark:bg-gray-700 text-gray-600 dark:text-gray-400 rounded text-xs whitespace-nowrap"
                            >
                              {evidence}
                            </span>
                          ))}
                        </div>
                      </div>
                    )}
                  </div>
                )}
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
}