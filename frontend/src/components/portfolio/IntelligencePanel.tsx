import { useAppStore } from '@/store/appStore';
import { formatRelativeTime } from '@/utils/helpers';
import { ExternalLink, AlertCircle, ChevronDown } from 'lucide-react';
import { useState } from 'react';

export default function IntelligencePanel() {
  const { alerts } = useAppStore();
  const [expandedAlert, setExpandedAlert] = useState<string | null>(null);

  const getSeverityColor = (severity: string) => {
    switch (severity) {
      case 'HIGH': return 'border-l-red-500 bg-red-50/80 dark:bg-red-900/15';
      case 'MEDIUM': return 'border-l-amber-400 bg-amber-50/70 dark:bg-amber-900/15';
      case 'LOW': return 'border-l-gray-400 bg-gray-50/80 dark:bg-gray-900/15';
      default: return 'border-l-gray-300 bg-gray-50/80 dark:bg-gray-900/15';
    }
  };

  const getSeverityBadge = (severity: string) => {
    switch (severity) {
      case 'HIGH': return 'bg-red-100 text-red-700 border-red-200 dark:bg-red-500/10 dark:text-red-300 dark:border-red-500/30';
      case 'MEDIUM': return 'bg-amber-100 text-amber-700 border-amber-200 dark:bg-amber-500/10 dark:text-amber-300 dark:border-amber-500/30';
      case 'LOW': return 'bg-gray-100 text-gray-600 border-gray-200 dark:bg-gray-700/40 dark:text-gray-300 dark:border-gray-600/40';
      default: return 'bg-gray-100 text-gray-600 border-gray-200 dark:bg-gray-700/40 dark:text-gray-300 dark:border-gray-600/40';
    }
  };

  const getAgentBadge = (agentType: string) => {
    switch (agentType) {
      case 'RISK': return 'bg-red-50 text-red-600 border-red-200 dark:bg-red-500/10 dark:text-red-300 dark:border-red-500/30';
      case 'ALPHA': return 'bg-emerald-50 text-emerald-600 border-emerald-200 dark:bg-emerald-500/10 dark:text-emerald-300 dark:border-emerald-500/30';
      case 'DEVILS_ADVOCATE': return 'bg-gray-100 text-gray-600 border-gray-200 dark:bg-gray-700/40 dark:text-gray-300 dark:border-gray-600/40';
      case 'BEHAVIORAL': return 'bg-amber-50 text-amber-600 border-amber-200 dark:bg-amber-500/10 dark:text-amber-300 dark:border-amber-500/30';
      default: return 'bg-gray-100 text-gray-600 border-gray-200 dark:bg-gray-700/40 dark:text-gray-300 dark:border-gray-600/40';
    }
  };

  return (
    <div className="w-full h-full flex flex-col bg-transparent overflow-hidden">
      {/* Scrollable Content */}
      <div className="flex-1 overflow-y-auto custom-scrollbar">
        {/* Alerts Content */}
        {alerts.length === 0 ? (
          <div className="p-4 text-xs text-gray-500 dark:text-gray-400 text-center h-full flex items-center justify-center">
            <span>No alerts</span>
          </div>
        ) : (
          <div className="divide-y divide-gray-200/70 dark:divide-gray-700/60">
            {alerts.slice(0, 10).map((alert) => {
              const isExpanded = expandedAlert === alert.id;
              return (
                <button
                  key={alert.id}
                  onClick={() => setExpandedAlert(isExpanded ? null : alert.id)}
                  className={`w-full text-left px-3 py-2.5 hover:bg-white/70 dark:hover:bg-gray-800/30 transition-colors border-l-2 ${getSeverityColor(alert.severity)}`}
                >
                  <div className="flex items-start justify-between gap-2 min-w-0">
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-2 mb-1">
                        <span className={`text-[10px] font-semibold uppercase tracking-wide px-2 py-0.5 rounded-full border ${getAgentBadge(alert.agentType)}`}>
                          {alert.agentType.replace('_', ' ')}
                        </span>
                        <span className={`text-[10px] font-semibold uppercase tracking-wide px-2 py-0.5 rounded-full border ${getSeverityBadge(alert.severity)}`}>
                          {alert.severity}
                        </span>
                      </div>
                      <div className="text-xs text-gray-700 dark:text-gray-300 leading-relaxed break-words line-clamp-2">
                        {alert.message}
                      </div>
                      {isExpanded && (
                        <div className="mt-1.5 text-xs text-gray-500 dark:text-gray-400">
                          {new Date(alert.timestamp).toLocaleString()}
                        </div>
                      )}
                    </div>
                    <ChevronDown 
                      className={`w-3 h-3 text-gray-400 flex-shrink-0 transition-transform mt-0.5 ${isExpanded ? 'rotate-180' : ''}`}
                    />
                  </div>
                </button>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
