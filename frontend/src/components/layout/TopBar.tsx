import { useNavigate } from 'react-router-dom';
import { useAppStore } from '@/store/appStore';
import { formatCurrency, formatPercent } from '@/utils/helpers';

export default function TopBar() {
  const navigate = useNavigate();
  const {
    isTerminalMode,
    toggleTerminalMode,
    portfolio,
    riskData,
  } = useAppStore();

  return (
    <div className="h-16 bg-white/90 dark:bg-gray-800/80 border-b border-gray-200/70 dark:border-gray-700/70 flex items-center justify-between px-6">
      {/* Left Section */}
      <div className="flex items-center space-x-6">
        <div
          className="flex items-center space-x-2 cursor-pointer"
          onClick={() => navigate('/')}
        >
          <div className="text-2xl font-semibold tracking-tight text-red-700">AURUM</div>
        </div>
      </div>

      {/* Right Section */}
      <div className="flex items-center space-x-6">
        {/* Portfolio Value */}
        {portfolio && (
          <div className="flex flex-col items-end">
            <div className="text-sm font-medium">
              {formatCurrency(portfolio.totalValue)}
            </div>
            <div
              className={`text-xs font-medium ${
                portfolio.todayPnL >= 0 ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-500 dark:text-red-400'
              }`}
            >
              {formatCurrency(portfolio.todayPnL)} (
              {formatPercent(portfolio.todayPnLPercent)})
            </div>
          </div>
        )}

        {/* Risk Score */}
        {riskData && (
          <div className="flex flex-col items-center">
            <div className="text-xs text-gray-500">AI Risk</div>
            <div
              className={`text-sm font-bold ${
                riskData.aiInsights.riskScore >= 70
                  ? 'text-red-500'
                  : riskData.aiInsights.riskScore >= 50
                  ? 'text-yellow-500'
                  : 'text-green-500'
              }`}
            >
              {riskData.aiInsights.riskScore}/100
            </div>
          </div>
        )}

        {/* Terminal Toggle */}
        <button
          onClick={toggleTerminalMode}
          className={`px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide transition-colors border ${
            isTerminalMode
              ? 'bg-emerald-600 text-white border-emerald-600'
              : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/70'
          }`}
        >
          {isTerminalMode ? 'TERMINAL' : 'UI'}
        </button>

        {/* Profile Menu */}
        <div className="flex items-center space-x-2">
          <div className="w-8 h-8 bg-red-600 rounded-full flex items-center justify-center text-white font-semibold">
            U
          </div>
        </div>
      </div>
    </div>
  );
}
