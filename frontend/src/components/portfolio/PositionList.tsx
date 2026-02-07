import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Position } from '@/types';
import { formatCurrency, formatPercent, getPnLColorClass } from '@/utils/helpers';
import { Search } from 'lucide-react';
import { apiClient } from '@/api/client';

interface PositionListProps {
  positions: Position[];
  filterType: string;
  setFilterType: (type: string) => void;
  searchQuery: string;
  setSearchQuery: (query: string) => void;
  onRefresh?: () => void;
  onViewPerformance?: (ticker: string) => void;
}

const FILTER_TYPES = [
  { value: 'all', label: 'All' },
  { value: 'long', label: 'Stocks & ETFs' },
  { value: 'options', label: 'Options' },
  { value: 'cash', label: 'Cash' },
];

export default function PositionList({
  positions,
  filterType,
  setFilterType,
  searchQuery,
  setSearchQuery,
  onRefresh,
  onViewPerformance,
}: PositionListProps) {
  return (
    <div className="flex flex-col h-full">
      {/* Filter Bar */}
      <div className="p-4 border-b border-gray-200/70 dark:border-gray-700/70 space-y-3 bg-white/90 dark:bg-gray-900/40">
        <div className="flex flex-wrap gap-2">
          {FILTER_TYPES.map((type) => (
            <button
              key={type.value}
              onClick={() => setFilterType(type.value)}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide transition-colors border ${
                filterType === type.value
                  ? 'bg-red-600 text-white border-red-600'
                  : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
              }`}
            >
              {type.label}
            </button>
          ))}
        </div>

        <div className="relative">
          <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400" size={16} />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search symbol..."
            className="w-full pl-9 pr-3 py-2 text-sm border border-gray-200/80 dark:border-gray-700/60 rounded-lg bg-white/90 dark:bg-gray-900/40 text-gray-700 dark:text-gray-200 focus:outline-none focus:ring-2 focus:ring-red-500/20"
          />
        </div>
      </div>

      {/* Position Cards */}
      <div className="flex-1 overflow-auto custom-scrollbar p-4 space-y-3">
        {positions.length === 0 ? (
          <div className="text-center text-gray-500 mt-8">No positions found</div>
        ) : (
          positions.map((position) => (
            <PositionCard 
              key={position.id} 
              position={position} 
              onRefresh={onRefresh}
              onViewPerformance={onViewPerformance}
            />
          ))
        )}
      </div>
    </div>
  );
}

function PositionCard({ position, onRefresh, onViewPerformance }: { 
  position: Position; 
  onRefresh?: () => void;
  onViewPerformance?: (ticker: string) => void;
}) {
  const [showActions, setShowActions] = useState(false);
  const [showAdjustModal, setShowAdjustModal] = useState(false);
  const [adjustQuantity, setAdjustQuantity] = useState('');
  const [adjustMode, setAdjustMode] = useState<'set' | 'offload'>('set');
  const [offloadQuantity, setOffloadQuantity] = useState('');
  const navigate = useNavigate();

  const handleView = () => {
    navigate(`/stock/${position.symbol}`);
  };

  const handleAdjust = () => {
    setAdjustQuantity(position.quantity.toString());
    setOffloadQuantity('');
    setAdjustMode('set');
    setShowAdjustModal(true);
  };

  const handleAdjustSubmit = async () => {
    try {
      if (adjustMode === 'offload') {
        const offload = parseFloat(offloadQuantity);
        if (!offload || offload <= 0) {
          alert('Please enter valid shares to offload');
          return;
        }
        if (offload > position.quantity) {
          alert('Offload amount exceeds current shares');
          return;
        }
        await apiClient.sellPosition({
          ticker: position.symbol,
          quantity: offload,
          price: position.currentPrice
        });
        apiClient.createDecision({
          symbol: position.symbol,
          action: 'SELL',
          intent: `Offloaded ${offload} shares`,
          outcome: 'PENDING',
          riskScore: 50
        }).catch(() => undefined);
      } else {
        const quantity = parseFloat(adjustQuantity);
        if (!quantity || quantity <= 0) {
          alert('Please enter valid quantity');
          return;
        }

        // If reducing position, use sell endpoint
        if (quantity < position.quantity) {
          await apiClient.sellPosition({
            ticker: position.symbol,
            quantity: position.quantity - quantity,
            price: position.currentPrice
          });
          apiClient.createDecision({
            symbol: position.symbol,
            action: 'SELL',
            intent: `Adjusted down to ${quantity} shares`,
            outcome: 'PENDING',
            riskScore: 50
          }).catch(() => undefined);
        } else if (quantity > position.quantity) {
          // If increasing position, use add endpoint
          await apiClient.addPosition({
            ticker: position.symbol,
            quantity: quantity - position.quantity,
            price: position.currentPrice,
            assetType: position.assetType || 'STOCK'
          });
          apiClient.createDecision({
            symbol: position.symbol,
            action: 'BUY',
            intent: `Adjusted up to ${quantity} shares`,
            outcome: 'PENDING',
            riskScore: 50
          }).catch(() => undefined);
        }
      }
      
      setShowAdjustModal(false);
      if (onRefresh) onRefresh();
    } catch (error) {
      console.error('Failed to adjust position:', error);
      alert('Failed to adjust position');
    }
  };

  const handleClose = async () => {
    if (!confirm(`Close position ${position.symbol}? This will sell all ${position.quantity} shares.`)) return;
    
    try {
      await apiClient.sellPosition({
        ticker: position.symbol,
        quantity: position.quantity,
        price: position.currentPrice,
      });
      apiClient.createDecision({
        symbol: position.symbol,
        action: 'SELL',
        intent: `Closed position (${position.quantity} shares)`,
        outcome: 'PENDING',
        riskScore: 50
      }).catch(() => undefined);
      if (onRefresh) onRefresh();
    } catch (error: any) {
      console.error('Failed to close position:', error);
      const errorMsg = error?.response?.data?.message || error.message || 'Unknown error occurred';
      alert(`Failed to close position: ${errorMsg}`);
    }
  };

  return (
    <div
      className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/60 rounded-lg p-4 hover:bg-white/90 dark:hover:bg-gray-900/60 transition-colors cursor-pointer"
      onMouseEnter={() => setShowActions(true)}
      onMouseLeave={() => setShowActions(false)}
    >
      <div className="space-y-3">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <h3 className="text-base font-semibold text-gray-900 dark:text-gray-100">{position.symbol}</h3>
            {position.assetType && (
              <span className="text-[10px] text-gray-500 dark:text-gray-400 border border-gray-200/70 dark:border-gray-700/60 px-2 py-0.5 rounded">
                {position.assetType}
              </span>
            )}
          </div>
          <div className={`text-sm font-semibold ${getPnLColorClass(position.unrealizedPnL)}`}>
            {formatPercent(position.unrealizedPnLPercent)}
          </div>
        </div>

        <div className="grid grid-cols-3 gap-3 text-xs">
          <div className="flex flex-col gap-1">
            <span className="text-[11px] text-gray-500 dark:text-gray-400">Quantity</span>
            <span className="font-medium text-gray-900 dark:text-gray-100 tabular-nums">{position.quantity}</span>
          </div>
          <div className="flex flex-col gap-1">
            <span className="text-[11px] text-gray-500 dark:text-gray-400">Buy price</span>
            <span className="font-medium text-gray-900 dark:text-gray-100 tabular-nums">{formatCurrency(position.entryPrice)}</span>
          </div>
          <div className="flex flex-col gap-1">
            <span className="text-[11px] text-gray-500 dark:text-gray-400">Current price</span>
            <span className="font-medium text-gray-900 dark:text-gray-100 tabular-nums">{formatCurrency(position.currentPrice)}</span>
          </div>
        </div>

        <div className="flex items-center justify-between text-xs">
          <span className="text-gray-500 dark:text-gray-400">P&L</span>
          <span className={`font-medium ${getPnLColorClass(position.unrealizedPnL)}`}>
            {formatCurrency(position.unrealizedPnL)} ({formatPercent(position.unrealizedPnLPercent)})
          </span>
        </div>

        {showActions && (
          <div className="flex gap-2 pt-2.5 mt-1.5 border-t border-gray-200/70 dark:border-gray-700/60">
            <button
              onClick={() => onViewPerformance?.(position.symbol)}
              className="flex-1 px-2.5 py-1.5 rounded text-xs font-medium border border-gray-200/80 dark:border-gray-700/60 text-gray-700 dark:text-gray-200 hover:bg-gray-100/70 dark:hover:bg-gray-800/50 transition-colors"
            >
              Chart
            </button>
            <button
              onClick={handleAdjust}
              className="flex-1 px-2.5 py-1.5 rounded text-xs font-medium border border-gray-200/80 dark:border-gray-700/60 text-gray-700 dark:text-gray-200 hover:bg-gray-100/70 dark:hover:bg-gray-800/50 transition-colors"
            >
              Adjust
            </button>
            <button
              onClick={handleClose}
              className="flex-1 px-2.5 py-1.5 rounded text-xs font-medium border border-red-200/80 text-red-600 hover:bg-red-50 dark:border-red-900/40 dark:text-red-400 dark:hover:bg-red-900/20 transition-colors"
            >
              Close
            </button>
          </div>
        )}

        {/* Adjust Position Modal */}
        {showAdjustModal && (
          <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50" onClick={() => setShowAdjustModal(false)}>
            <div className="bg-white dark:bg-gray-800 rounded p-5 w-80 border border-gray-200 dark:border-gray-700" onClick={(e) => e.stopPropagation()}>
              <h3 className="text-lg font-semibold mb-3">Adjust Position - {position.symbol}</h3>
              <div className="space-y-3">
                <div className="flex gap-2">
                  <button
                    onClick={() => setAdjustMode('set')}
                    className={`flex-1 px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide border transition-colors ${
                      adjustMode === 'set'
                        ? 'bg-red-600 text-white border-red-600'
                        : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
                    }`}
                  >
                    Set total
                  </button>
                  <button
                    onClick={() => setAdjustMode('offload')}
                    className={`flex-1 px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide border transition-colors ${
                      adjustMode === 'offload'
                        ? 'bg-red-600 text-white border-red-600'
                        : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
                    }`}
                  >
                    Offload
                  </button>
                </div>
                <div>
                  <label className="block text-sm mb-1 text-gray-600 dark:text-gray-400">
                    {adjustMode === 'offload' ? 'Shares to offload' : 'Total quantity'}
                  </label>
                  <input
                    type="number"
                    value={adjustMode === 'offload' ? offloadQuantity : adjustQuantity}
                    onChange={(e) =>
                      adjustMode === 'offload'
                        ? setOffloadQuantity(e.target.value)
                        : setAdjustQuantity(e.target.value)
                    }
                    className="w-full px-3 py-2 text-sm border border-gray-300 dark:border-gray-600 rounded focus:outline-none focus:border-red-500 dark:bg-gray-700"
                  />
                  <div className="text-xs text-gray-500 mt-1">Current: {position.quantity} shares</div>
                </div>
                <div className="text-xs text-gray-500 bg-gray-50 dark:bg-gray-700/50 p-2 rounded">
                  Will execute at current market price: {formatCurrency(position.currentPrice)}
                </div>
              </div>
              <div className="flex gap-2 mt-4">
                <button
                  onClick={() => setShowAdjustModal(false)}
                  className="flex-1 px-3 py-2 text-sm border border-gray-300 dark:border-gray-600 rounded hover:bg-gray-50 dark:hover:bg-gray-700 transition-colors"
                >
                  Cancel
                </button>
                <button
                  onClick={handleAdjustSubmit}
                  className="flex-1 px-3 py-2 text-sm bg-blue-600 text-white rounded hover:bg-blue-700 transition-colors"
                >
                  Save
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
