import { useEffect, useMemo, useState } from 'react';
import { apiClient } from '@/api/client';
import type { Decision } from '@/types';

type JournalItem = Decision & {
  quantity?: number;
  entryPrice?: number;
  currentPrice?: number;
  costBasis?: number;
  unrealizedPnL?: number;
  unrealizedPnLPercent?: number;
};

export default function DecisionJournal() {
  const [decisions, setDecisions] = useState<JournalItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [selectedDecision, setSelectedDecision] = useState<JournalItem | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [filterOutcome, setFilterOutcome] = useState<'all' | Decision['outcome']>('all');

  const loadDecisions = async () => {
    try {
      setLoading(true);
      setError(null);
      const positionsResponse = await apiClient.getPositions();
      const positions = positionsResponse?.value || positionsResponse || [];
      const synthetic = positions.map((pos: any, index: number) => ({
        id: -(index + 1),
        timestamp: new Date().toISOString(),
        symbol: pos.ticker,
        action: 'HOLD',
        intent: 'Imported from current holdings',
        outcome: 'PENDING' as const,
        riskScore: 50,
        pnl: Number(pos.unrealizedPnL) || 0,
        pnlPercent: Number(pos.returnPercentage) || 0,
        quantity: Number(pos.quantity) || 0,
        entryPrice: Number(pos.avgCost) || 0,
        currentPrice: Number(pos.currentPrice) || 0,
        costBasis: Number(pos.totalCost) || 0,
        unrealizedPnL: Number(pos.unrealizedPnL) || 0,
        unrealizedPnLPercent: Number(pos.returnPercentage) || 0,
      }));
      setDecisions(synthetic);
      if (synthetic.length && !selectedId) {
        setSelectedId(synthetic[0].id);
      }
    } catch (err) {
      console.error('Failed to load decisions:', err);
      setError('Unable to load holdings.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDecisions();
  }, []);

  useEffect(() => {
    if (!selectedId) {
      setSelectedDecision(null);
      return;
    }
    const local = decisions.find((d) => d.id === selectedId) || null;
    setSelectedDecision(local);
  }, [selectedId, decisions]);

  const filteredDecisions = useMemo(() => {
    return decisions.filter((decision) => {
      if (filterOutcome !== 'all' && decision.outcome !== filterOutcome) return false;
      if (!searchQuery.trim()) return true;
      const term = searchQuery.toLowerCase();
      return (
        decision.symbol.toLowerCase().includes(term) ||
        decision.action.toLowerCase().includes(term) ||
        decision.intent.toLowerCase().includes(term)
      );
    });
  }, [decisions, filterOutcome, searchQuery]);

  const detail = selectedDecision || decisions.find((d) => d.id === selectedId) || null;

  return (
    <div className="h-full flex flex-col gap-5 p-5 overflow-auto">
      <div className="flex items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white">Decision Journal</h1>
          <p className="text-sm text-gray-500 dark:text-gray-400 mt-1">
            Track and review all trading decisions with contracts and outcomes.
          </p>
          {error && <p className="text-xs text-red-500 mt-2">{error}</p>}
        </div>
      </div>

      <div className="flex gap-5">
        <div className="w-[360px] bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg overflow-hidden">
          <div className="p-4 border-b border-gray-200/70 dark:border-gray-700/70">
            <h3 className="text-base font-semibold text-gray-900 dark:text-white">Decision Timeline</h3>
            <div className="mt-3 flex flex-col gap-2">
              <input
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search symbol, action, intent..."
                className="input"
              />
              <div className="flex gap-2">
                <select
                  value={filterOutcome}
                  onChange={(e) => setFilterOutcome(e.target.value as 'all' | Decision['outcome'])}
                  className="input"
                >
                  <option value="all">All outcomes</option>
                  <option value="PENDING">Pending</option>
                  <option value="WIN">Win</option>
                  <option value="LOSS">Loss</option>
                </select>
              </div>
            </div>
          </div>
          <div className="max-h-[520px] overflow-auto custom-scrollbar">
            {loading ? (
              <div className="p-4 text-sm text-gray-500">Loading decisions...</div>
            ) : filteredDecisions.length === 0 ? (
              <div className="p-4 text-sm text-gray-500">No decisions found.</div>
            ) : (
              filteredDecisions.map((decision) => (
                <button
                  key={decision.id}
                  onClick={() => setSelectedId(decision.id)}
                  className={`w-full text-left px-4 py-3 border-b border-gray-200/70 dark:border-gray-700/60 hover:bg-gray-50/70 dark:hover:bg-gray-800/40 transition-colors ${
                    decision.id === selectedId ? 'bg-red-50/80 dark:bg-red-500/10' : ''
                  }`}
                >
                  <div className="flex items-center justify-between">
                    <div className="text-sm font-semibold text-gray-900 dark:text-white">
                      {decision.symbol}
                    </div>
                    <span className="text-[11px] text-gray-400">{decision.action}</span>
                  </div>
                  <div className="text-[11px] text-gray-500 dark:text-gray-400 line-clamp-1 mt-1">
                    {decision.intent}
                  </div>
                  <div className="text-[11px] text-gray-400 mt-1">
                    {new Date(decision.timestamp).toLocaleString()}
                  </div>
                </button>
              ))
            )}
          </div>
        </div>

        <div className="flex-1 bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-5">
          <h3 className="text-base font-semibold text-gray-900 dark:text-white">Decision Detail</h3>
          {!detail ? (
            <div className="h-64 flex items-center justify-center text-gray-500 text-sm">
              Select a decision to view details.
            </div>
          ) : (
            <div className="mt-4 space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div className="bg-white/80 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
                  <div className="text-[11px] text-gray-500">Symbol</div>
                  <div className="text-lg font-semibold text-gray-900 dark:text-white">{detail.symbol}</div>
                </div>
                <div className="bg-white/80 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
                  <div className="text-[11px] text-gray-500">Action</div>
                  <div className="text-lg font-semibold text-gray-900 dark:text-white">{detail.action}</div>
                </div>
                <div className="bg-white/80 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
                  <div className="text-[11px] text-gray-500">Outcome</div>
                  <div className="text-lg font-semibold text-gray-900 dark:text-white">{detail.outcome}</div>
                </div>
              </div>
              <div className="grid grid-cols-3 gap-4">
                <div className="bg-white/80 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
                  <div className="text-[11px] text-gray-500">Quantity</div>
                  <div className="text-lg font-semibold text-gray-900 dark:text-white">{detail.quantity ?? 0}</div>
                </div>
                <div className="bg-white/80 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
                  <div className="text-[11px] text-gray-500">Entry Price</div>
                  <div className="text-lg font-semibold text-gray-900 dark:text-white">
                    {detail.entryPrice ? `$${detail.entryPrice.toFixed(2)}` : '—'}
                  </div>
                </div>
                <div className="bg-white/80 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
                  <div className="text-[11px] text-gray-500">Current Price</div>
                  <div className="text-lg font-semibold text-gray-900 dark:text-white">
                    {detail.currentPrice ? `$${detail.currentPrice.toFixed(2)}` : '—'}
                  </div>
                </div>
              </div>
              <div className="bg-white/80 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
                <div className="text-[11px] text-gray-500 mb-2">Intent</div>
                <p className="text-sm text-gray-700 dark:text-gray-200">{detail.intent}</p>
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div className="bg-white/80 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
                  <div className="text-[11px] text-gray-500">P&L</div>
                  <div className="text-lg font-semibold text-gray-900 dark:text-white">
                    {detail.pnl !== undefined && detail.pnl !== null ? `$${detail.pnl.toFixed(2)}` : '—'}
                  </div>
                </div>
                <div className="bg-white/80 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
                  <div className="text-[11px] text-gray-500">P&L %</div>
                  <div className="text-lg font-semibold text-gray-900 dark:text-white">
                    {detail.pnlPercent !== undefined && detail.pnlPercent !== null ? `${detail.pnlPercent.toFixed(2)}%` : '—'}
                  </div>
                </div>
              </div>
              <div className="text-[11px] text-gray-400">Logged {new Date(detail.timestamp).toLocaleString()}</div>
            </div>
          )}
        </div>
      </div>

    </div>
  );
}
