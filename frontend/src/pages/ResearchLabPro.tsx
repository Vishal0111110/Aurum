import { useState, useEffect } from 'react';
import {
  Plus,
  Search,
  TrendingUp,
  AlertTriangle,
  CheckCircle,
  X,
  Download,
  Trash2,
  Zap,
  BarChart3,
  Clock,
} from 'lucide-react';
import { AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip as RechartsTooltip, ResponsiveContainer } from 'recharts';
import alphaVantageClient from '@/api/alphaVantageClient';
import {
  calculateBacktestMetrics,
  calculateDailyReturns,
  monteCarloBoldsimulation,
  BacktestResults,
} from '@/utils/financialCalculations';

interface Hypothesis {
  id: string;
  name: string;
  objective: string;
  status: 'draft' | 'validating' | 'paper' | 'passed' | 'failed' | 'promoted';
  config: {
    capital: number;
    positionSize: number;
    horizon: number;
    entryRules: string;
    exitRules: string;
    riskLimit: number;
    symbols: string[]; // Stock symbols to trade
  };
  backtest: {
    metrics: BacktestResults;
    equityCurve: Array<{ date: string; value: number }>;
    runDate: string;
    historicalDataCount: number;
  } | null;
  stressTest: {
    monteCarloResults: {
      expectedReturn: number;
      returnRange: [number, number];
      probabilityOfLoss: number;
      confidenceInterval: [number, number];
    };
    runDate: string;
  } | null;
  paperTrading: {
    daysActive: number;
    currentPnL: number;
    currentReturn: number;
    positions: PaperPosition[];
    startDate: string;
    maxDrawdown: number;
    trades: number;
    dailyUpdates: Array<{ date: string; value: number }>;
  } | null;
  promotionChecklist: {
    sharpeTarget: boolean;
    maxDDTarget: boolean;
    paperTradingDays: boolean;
    accuracyMatch: boolean;
    stressPassed: boolean;
  };
  createdAt: string;
  updatedAt: string;
}

interface PaperPosition {
  symbol: string;
  quantity: number;
  entryPrice: number;
  currentPrice: number;
  pnl: number;
  pnlPercent: number;
  entryDate: string;
}

const Tooltip = ({ text, children }: { text: string; children: React.ReactNode }) => {
  const [show, setShow] = useState(false);
  return (
    <div className="relative inline-block">
      <div onMouseEnter={() => setShow(true)} onMouseLeave={() => setShow(false)}>
        {children}
      </div>
      {show && (
        <div className="absolute bottom-full left-1/2 transform -translate-x-1/2 mb-2 px-3 py-2 bg-gray-900 dark:bg-gray-700 text-white text-xs rounded max-w-xs z-50">
          {text}
          <div className="absolute top-full left-1/2 transform -translate-x-1/2 border-4 border-transparent border-t-gray-900 dark:border-t-gray-700"></div>
        </div>
      )}
    </div>
  );
};

const loadFromStorage = (): Hypothesis[] => {
  try {
    const stored = localStorage.getItem('research_lab_hypotheses_prod');
    return stored ? JSON.parse(stored) : [];
  } catch {
    return [];
  }
};

const saveToStorage = (hypotheses: Hypothesis[]) => {
  localStorage.setItem('research_lab_hypotheses_prod', JSON.stringify(hypotheses));
};

const getStatusColor = (status: Hypothesis['status']) => {
  const colors: Record<Hypothesis['status'], string> = {
    draft: 'bg-gray-100 text-gray-800 dark:bg-gray-700 dark:text-gray-200',
    validating: 'bg-blue-100 text-blue-800 dark:bg-blue-900 dark:text-blue-200',
    paper: 'bg-yellow-100 text-yellow-800 dark:bg-yellow-900 dark:text-yellow-200',
    passed: 'bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200',
    failed: 'bg-red-100 text-red-800 dark:bg-red-900 dark:text-red-200',
    promoted: 'bg-purple-100 text-purple-800 dark:bg-purple-900 dark:text-purple-200',
  };
  return colors[status];
};

export default function ResearchLab() {
  const [hypotheses, setHypotheses] = useState<Hypothesis[]>(loadFromStorage());
  const [selectedHypothesis, setSelectedHypothesis] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<'backtest' | 'stress' | 'paper' | 'promote'>('backtest');
  const [showNewModal, setShowNewModal] = useState(false);
  const [showBacktestConfig, setShowBacktestConfig] = useState(false);
  const [showProgress, setShowProgress] = useState(false);
  const [progress, setProgress] = useState(0);
  const [progressStep, setProgressStep] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [filterStatus, setFilterStatus] = useState<'all' | Hypothesis['status']>('all');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [newHypothesis, setNewHypothesis] = useState({
    name: '',
    objective: '',
    capital: '100000',
    positionSize: '5',
    horizon: '30',
    riskLimit: '2',
    symbols: 'AAPL,MSFT,GOOGL',
    entryRules: '',
    exitRules: '',
  });

  const [backtestConfig, setBacktestConfig] = useState({
    daysBack: '1000', // ~4 years of trading days
    testType: 'full', // full, walk-forward, rolling
  });

  useEffect(() => {
    saveToStorage(hypotheses);
  }, [hypotheses]);

  const filteredHypotheses = hypotheses.filter((h) => {
    const matchesSearch = h.name.toLowerCase().includes(searchQuery.toLowerCase());
    const matchesStatus = filterStatus === 'all' || h.status === filterStatus;
    return matchesSearch && matchesStatus;
  });

  const selected = hypotheses.find((h) => h.id === selectedHypothesis);

  const handleAddHypothesis = () => {
    if (!newHypothesis.name || !newHypothesis.objective || !newHypothesis.symbols) return;

    const hypothesis: Hypothesis = {
      id: Date.now().toString(),
      name: newHypothesis.name,
      objective: newHypothesis.objective,
      status: 'draft',
      config: {
        capital: parseInt(newHypothesis.capital) || 100000,
        positionSize: parseInt(newHypothesis.positionSize) || 5,
        horizon: parseInt(newHypothesis.horizon) || 30,
        riskLimit: parseFloat(newHypothesis.riskLimit) || 2,
        symbols: newHypothesis.symbols.split(',').map((s) => s.trim().toUpperCase()),
        entryRules: newHypothesis.entryRules,
        exitRules: newHypothesis.exitRules,
      },
      backtest: null,
      stressTest: null,
      paperTrading: null,
      promotionChecklist: {
        sharpeTarget: false,
        maxDDTarget: false,
        paperTradingDays: false,
        accuracyMatch: false,
        stressPassed: false,
      },
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    };

    setHypotheses([...hypotheses, hypothesis]);
    setNewHypothesis({
      name: '',
      objective: '',
      capital: '100000',
      positionSize: '5',
      horizon: '30',
      riskLimit: '2',
      symbols: 'AAPL,MSFT,GOOGL',
      entryRules: '',
      exitRules: '',
    });
    setShowNewModal(false);
    setSelectedHypothesis(hypothesis.id);
  };

  const handleRunBacktest = async () => {
    if (!selected) return;

    setShowBacktestConfig(false);
    setShowProgress(true);
    setProgress(0);
    setProgressStep('');
    setError(null);
    setLoading(true);

    try {
      // Step 1: Fetch historical data
      setProgressStep(`Fetching ${selected.config.symbols.length} stock symbols...`);
      setProgress(20);

      const allPrices: number[][] = [];
      const daysBack = parseInt(backtestConfig.daysBack) || 1000;

      for (let i = 0; i < selected.config.symbols.length; i++) {
        const symbol = selected.config.symbols[i];
        setProgressStep(`Fetching ${symbol}... (${i + 1}/${selected.config.symbols.length})`);
        
        try {
          // Use 'compact' for free tier (100 data points = ~100 trading days = 5 months)
          // Premium users can upgrade API key for 'full' (20+ years)
          const data = await alphaVantageClient.getDailyData(symbol, 'compact');

          if (!data || data.length === 0) {
            throw new Error(`No data found for symbol: ${symbol}. Check: 1) Symbol is valid (NASDAQ/NYSE format), 2) API key is valid, 3) Alpha Vantage service is working`);
          }

          const closePrices = data.slice(-daysBack).map((d: any) => d.close);
          if (closePrices.length === 0) {
            throw new Error(`No price data after filtering for symbol: ${symbol}`);
          }
          
          allPrices.push(closePrices);
        } catch (symbolError) {
          const msg = symbolError instanceof Error ? symbolError.message : String(symbolError);
          throw new Error(`Failed to fetch ${symbol}: ${msg}`);
        }

        setProgress(20 + (((i + 1) / selected.config.symbols.length) * 30));
      }

      // Step 2: Use first symbol's prices for backtest (simplified approach)
      setProgressStep('Calculating metrics...');
      setProgress(55);

      const prices = allPrices[0];
      const metrics = calculateBacktestMetrics(prices, selected.config.capital);

      // Generate equity curve
      const equityCurve: Array<{ date: string; value: number }> = [];
      let capital = selected.config.capital;
      const returns = calculateDailyReturns(prices);

      prices.slice(0, Math.min(prices.length, 250)).forEach((_price, idx) => {
        if (idx === 0) {
          equityCurve.push({ date: `Day ${idx}`, value: capital });
        } else {
          capital *= 1 + returns[idx - 1];
          equityCurve.push({
            date: `Day ${idx}`,
            value: Math.round(capital * 100) / 100,
          });
        }
      });

      setProgress(85);
      setProgressStep('Running Monte Carlo simulation (1000 iterations)...');

      const mcResults = monteCarloBoldsimulation(returns);

      setProgress(95);
      setProgressStep('Generating report...');

      // Update hypothesis with backtest results
      setHypotheses((prev) =>
        prev.map((h) =>
          h.id === selected.id
            ? {
                ...h,
                status: 'validating',
                backtest: {
                  metrics,
                  equityCurve,
                  runDate: new Date().toISOString(),
                  historicalDataCount: prices.length,
                },
                stressTest: {
                  monteCarloResults: mcResults,
                  runDate: new Date().toISOString(),
                },
                promotionChecklist: {
                  ...h.promotionChecklist,
                  sharpeTarget: metrics.sharpeRatio > 1.0,
                  maxDDTarget: metrics.maxDrawdown > -20,
                  stressPassed: mcResults.probabilityOfLoss < 0.25,
                },
                updatedAt: new Date().toISOString(),
              }
            : h
        )
      );

      setProgress(100);
      setTimeout(() => {
        setShowProgress(false);
      }, 500);
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : 'Unknown error occurred';
      setError(errorMessage);
      console.error('Backtest error:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleStartPaperTrading = async () => {
    if (!selected) return;

    setShowProgress(true);
    setProgressStep('Fetching current prices...');
    setProgress(30);

    try {
      const positions: PaperPosition[] = [];

      for (let i = 0; i < selected.config.symbols.length; i++) {
        const symbol = selected.config.symbols[i];
        const quote = await alphaVantageClient.getQuote(symbol);

        if (quote) {
          const capitalPerPosition = selected.config.capital / selected.config.symbols.length;
          const quantity = Math.floor(capitalPerPosition / quote.price);

          positions.push({
            symbol,
            quantity,
            entryPrice: quote.price,
            currentPrice: quote.price,
            pnl: 0,
            pnlPercent: 0,
            entryDate: new Date().toISOString(),
          });
        }

        setProgress(30 + (((i + 1) / selected.config.symbols.length) * 70));
      }

      setProgress(100);

      setHypotheses((prev) =>
        prev.map((h) =>
          h.id === selected.id
            ? {
                ...h,
                status: 'paper',
                paperTrading: {
                  daysActive: 0,
                  currentPnL: 0,
                  currentReturn: 0,
                  positions,
                  startDate: new Date().toISOString(),
                  maxDrawdown: 0,
                  trades: 0,
                  dailyUpdates: [{ date: new Date().toISOString().split('T')[0], value: selected.config.capital }],
                },
                updatedAt: new Date().toISOString(),
              }
            : h
        )
      );

      setTimeout(() => {
        setShowProgress(false);
      }, 500);
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : 'Unknown error occurred';
      setError(errorMessage);
    }
  };

  const handlePromote = (hypothesisId: string) => {
    setHypotheses((prev) =>
      prev.map((h) =>
        h.id === hypothesisId
          ? {
              ...h,
              status: 'promoted',
              updatedAt: new Date().toISOString(),
            }
          : h
      )
    );
  };

  const handleDelete = (hypothesisId: string) => {
    if (window.confirm('Delete this hypothesis? This action cannot be undone.')) {
      setHypotheses((prev) => prev.filter((h) => h.id !== hypothesisId));
      setSelectedHypothesis(null);
    }
  };

  const handleExport = (hypothesis: Hypothesis) => {
    const data = JSON.stringify(hypothesis, null, 2);
    const blob = new Blob([data], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${hypothesis.name}-report.json`;
    a.click();
  };

  return (
    <div className="h-full flex flex-col">
      {/* Header */}
      <div className="px-6 py-4 border-b border-gray-200/70 dark:border-gray-700/70 bg-white/90 dark:bg-gray-800/80">
        <div className="flex justify-between items-start mb-4">
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white">Research Lab</h1>
            <p className="text-sm text-gray-500 dark:text-gray-400 mt-1">
              Backtest strategies with real market data
            </p>
          </div>
          <Tooltip text="Create new trading strategy">
            <button
              onClick={() => setShowNewModal(true)}
              className="flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-semibold uppercase tracking-wide border transition-colors bg-red-600 text-white border-red-600 hover:bg-red-700"
            >
              <Plus className="w-4 h-4" />
              New Strategy
            </button>
          </Tooltip>
        </div>

        {/* Error Display */}
        {error && (
          <div className="mb-4 p-4 bg-red-50 dark:bg-red-900/20 border border-red-200 dark:border-red-800 rounded-lg">
            <p className="text-sm text-red-800 dark:text-red-200">
              <strong>Error:</strong> {error}
            </p>
          </div>
        )}

        {/* Search & Filter */}
        <div className="flex gap-4">
          <div className="flex-1 relative">
            <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400 w-4 h-4" />
            <input
              type="text"
              placeholder="Search strategies..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="w-full pl-10 pr-4 py-2 text-sm border border-gray-200/80 dark:border-gray-700/80 rounded-lg bg-white/90 dark:bg-gray-900/40 text-gray-700 dark:text-gray-200 focus:outline-none focus:ring-2 focus:ring-red-500/20"
            />
          </div>
          <select
            value={filterStatus}
            onChange={(e) => setFilterStatus(e.target.value as typeof filterStatus)}
            className="px-4 py-2 text-sm border border-gray-200/80 dark:border-gray-700/80 rounded-lg bg-white/90 dark:bg-gray-900/40 text-gray-700 dark:text-gray-200 focus:outline-none focus:ring-2 focus:ring-red-500/20"
          >
            <option value="all">All</option>
            <option value="draft">Draft</option>
            <option value="validating">Validating</option>
            <option value="paper">Paper</option>
            <option value="promoted">Promoted</option>
          </select>
        </div>
      </div>

      {/* Progress Overlay */}
      {showProgress && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-40">
          <div className="bg-white dark:bg-gray-800 p-10 rounded-lg shadow-2xl text-center max-w-md">
            <div className="w-16 h-16 rounded-full border-4 border-gray-300 dark:border-gray-600 border-t-blue-600 animate-spin mx-auto mb-6"></div>
            <p className="text-gray-900 dark:text-white font-semibold mb-2">{Math.round(progress)}%</p>
            <p className="text-sm text-gray-600 dark:text-gray-400 mb-4 min-h-[20px]">{progressStep}</p>
            <div className="w-full bg-gray-200 dark:bg-gray-700 rounded-full h-2">
              <div className="bg-blue-600 h-2 rounded-full transition-all" style={{ width: `${progress}%` }}></div>
            </div>
          </div>
        </div>
      )}

      {/* Main Content */}
      <div className="flex-1 overflow-hidden flex gap-6 p-6">
        {/* LEFT: Hypothesis Library */}
        <div className="w-80 flex flex-col gap-4">
          <div className="bg-gray-50 dark:bg-gray-800 rounded-lg border border-gray-200 dark:border-gray-700 flex-1 overflow-auto">
            {filteredHypotheses.length === 0 ? (
              <div className="flex items-center justify-center h-full text-gray-500 text-sm p-6 text-center">
                <div>
                  <BarChart3 className="w-8 h-8 mx-auto mb-2 opacity-50" />
                  <p>No strategies yet</p>
                  <p className="text-xs mt-1">Create one to get started</p>
                </div>
              </div>
            ) : (
              <div className="space-y-2 p-4">
                {filteredHypotheses.map((h) => (
                  <button
                    key={h.id}
                    onClick={() => setSelectedHypothesis(h.id)}
                    className={`w-full p-4 rounded-lg border-2 text-left transition-colors ${
                      selectedHypothesis === h.id
                        ? 'border-blue-600 bg-blue-50 dark:bg-blue-900/30'
                        : 'border-transparent bg-white dark:bg-gray-700 hover:border-gray-300 dark:hover:border-gray-600'
                    }`}
                  >
                    <div className="flex items-start justify-between mb-2">
                      <h4 className="font-semibold text-sm text-gray-900 dark:text-white truncate pr-2">{h.name}</h4>
                      <div className={`flex-shrink-0 px-2 py-1 rounded text-xs font-medium whitespace-nowrap ${getStatusColor(h.status)}`}>
                        {h.status}
                      </div>
                    </div>
                    <p className="text-xs text-gray-600 dark:text-gray-400 mb-3 line-clamp-2">{h.objective}</p>

                    {/* Metrics Preview */}
                    {h.backtest && (
                      <div className="grid grid-cols-2 gap-2 text-xs mb-3 pb-3 border-b border-gray-200 dark:border-gray-600">
                        <div>
                          <span className="text-gray-600 dark:text-gray-400">Sharpe</span>
                          <p className={`font-semibold ${h.backtest.metrics.sharpeRatio > 1 ? 'text-green-600' : 'text-orange-600'}`}>
                            {h.backtest.metrics.sharpeRatio.toFixed(2)}
                          </p>
                        </div>
                        <div>
                          <span className="text-gray-600 dark:text-gray-400">Return</span>
                          <p className={`font-semibold ${h.backtest.metrics.totalReturn > 0 ? 'text-green-600' : 'text-red-600'}`}>
                            {h.backtest.metrics.totalReturn.toFixed(1)}%
                          </p>
                        </div>
                      </div>
                    )}

                    {/* Symbols */}
                    <div className="text-xs text-gray-500 dark:text-gray-400">
                      {h.config.symbols.join(', ')}
                    </div>
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* CENTER: Workspace */}
        <div className="flex-1 flex flex-col gap-4">
          {!selected ? (
            <div className="flex items-center justify-center h-full text-gray-500">
              <div className="text-center">
                <TrendingUp className="w-16 h-16 mx-auto mb-4 opacity-30" />
                <p className="text-lg font-medium">Select a strategy to begin</p>
                <p className="text-sm mt-2">Create one with real stock symbols</p>
              </div>
            </div>
          ) : (
            <>
              {/* Workspace Header */}
              <div className="bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-lg p-6">
                <div className="flex justify-between items-start mb-6">
                  <div className="flex-1">
                    <h2 className="text-2xl font-bold text-gray-900 dark:text-white">{selected.name}</h2>
                    <p className="text-gray-600 dark:text-gray-400 mt-2 text-sm">{selected.objective}</p>
                    <p className="text-xs text-gray-500 mt-2">Symbols: {selected.config.symbols.join(' • ')}</p>
                  </div>
                  <div className={`px-3 py-1 rounded-full font-medium text-sm ${getStatusColor(selected.status)}`}>
                    {selected.status.toUpperCase()}
                  </div>
                </div>

                {/* Action Buttons */}
                <div className="flex flex-wrap gap-3">
                  {selected.status === 'draft' && (
                    <>
                        <Tooltip text="Run backtest on real historical data">
                          <button
                            onClick={() => setShowBacktestConfig(true)}
                            disabled={loading}
                            className="flex items-center gap-2 px-4 py-2 bg-blue-600 text-white text-sm rounded-lg hover:bg-blue-700 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                          >
                            <Zap className="w-4 h-4" />
                            {loading ? 'Running...' : 'Backtest'}
                          </button>
                        </Tooltip>
                    </>
                  )}

                  {selected.status === 'validating' && (
                    <>
                      <Tooltip text="Start paper trading with live quotes">
                        <button
                          onClick={handleStartPaperTrading}
                          disabled={loading}
                          className="flex items-center gap-2 px-4 py-2 bg-green-600 text-white text-sm rounded-lg hover:bg-green-700 transition-colors disabled:opacity-50"
                        >
                          <Clock className="w-4 h-4" />
                          {loading ? 'Starting...' : 'Paper Trade'}
                        </button>
                      </Tooltip>
                    </>
                  )}

                  {selected.status === 'paper' && (
                    <div className="flex items-center gap-2 px-4 py-2 bg-yellow-100 dark:bg-yellow-900/30 text-yellow-900 dark:text-yellow-100 text-sm rounded-lg border border-yellow-200 dark:border-yellow-800">
                      <Clock className="w-4 h-4" />
                      Active in Paper Trading
                    </div>
                  )}

                  <button
                    onClick={() => handleExport(selected)}
                    className="ml-auto flex items-center gap-2 px-4 py-2 bg-gray-300 dark:bg-gray-700 text-gray-900 dark:text-white text-sm rounded-lg hover:bg-gray-400 dark:hover:bg-gray-600 transition-colors"
                  >
                    <Download className="w-4 h-4" />
                    Export
                  </button>

                  <button
                    onClick={() => handleDelete(selected.id)}
                    className="flex items-center gap-2 px-4 py-2 bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-200 text-sm rounded-lg hover:bg-red-200 dark:hover:bg-red-900/50 transition-colors"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>

                {/* Tabs */}
                <div className="mt-6 flex gap-2 border-b border-gray-200 dark:border-gray-700">
                  {['backtest', 'stress', 'paper', 'promote'].map((tab) => (
                    <button
                      key={tab}
                      onClick={() => setActiveTab(tab as typeof activeTab)}
                      disabled={
                        (tab === 'backtest' && !selected.backtest) ||
                        (tab === 'stress' && !selected.stressTest) ||
                        (tab === 'paper' && !selected.paperTrading)
                      }
                      className={`px-4 py-2 font-medium text-sm border-b-2 transition-colors ${
                        activeTab === tab
                          ? 'border-blue-600 text-blue-600'
                          : 'border-transparent text-gray-600 dark:text-gray-400 hover:text-gray-900 dark:hover:text-white'
                      } ${
                        (tab === 'backtest' && !selected.backtest) ||
                        (tab === 'stress' && !selected.stressTest) ||
                        (tab === 'paper' && !selected.paperTrading)
                          ? 'opacity-40 cursor-not-allowed'
                          : ''
                      }`}
                    >
                      {tab.charAt(0).toUpperCase() + tab.slice(1)}
                      {tab === 'backtest' && selected.backtest && <CheckCircle className="w-4 h-4 ml-1 inline text-green-600" />}
                      {tab === 'stress' && selected.stressTest && <CheckCircle className="w-4 h-4 ml-1 inline text-green-600" />}
                      {tab === 'paper' && selected.paperTrading && <CheckCircle className="w-4 h-4 ml-1 inline text-green-600" />}
                    </button>
                  ))}
                </div>
              </div>

              {/* Tab Content */}
              <div className="flex-1 overflow-auto space-y-4 pb-4">
                {activeTab === 'backtest' && selected.backtest && (
                  <>
                    <div className="bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-lg p-6">
                      <div className="flex items-center justify-between mb-4">
                        <h3 className="text-lg font-semibold text-gray-900 dark:text-white">
                          Equity Curve
                        </h3>
                      </div>
                      <ResponsiveContainer width="100%" height={300}>
                        <AreaChart data={selected.backtest.equityCurve}>
                          <defs>
                            <linearGradient id="colorValue" x1="0" y1="0" x2="0" y2="1">
                              <stop offset="5%" stopColor="#3b82f6" stopOpacity={0.8} />
                              <stop offset="95%" stopColor="#3b82f6" stopOpacity={0.1} />
                            </linearGradient>
                          </defs>
                          <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                          <XAxis dataKey="date" stroke="#9ca3af" />
                          <YAxis stroke="#9ca3af" />
                          <RechartsTooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px', color: '#fff' }} />
                          <Area type="monotone" dataKey="value" stroke="#3b82f6" fillOpacity={1} fill="url(#colorValue)" />
                        </AreaChart>
                      </ResponsiveContainer>
                    </div>

                    <div className="grid grid-cols-3 gap-4">
                      {[
                        {
                          label: 'Sharpe Ratio',
                          value: selected.backtest.metrics.sharpeRatio.toFixed(2),
                          unit: '',
                          target: '> 1.0',
                          passed: selected.backtest.metrics.sharpeRatio > 1,
                        },
                        {
                          label: 'Total Return',
                          value: selected.backtest.metrics.totalReturn.toFixed(1),
                          unit: '%',
                          target: '> 0%',
                          passed: selected.backtest.metrics.totalReturn > 0,
                        },
                        {
                          label: 'Max Drawdown',
                          value: Math.abs(selected.backtest.metrics.maxDrawdown).toFixed(1),
                          unit: '%',
                          target: '< 20%',
                          passed: selected.backtest.metrics.maxDrawdown > -20,
                        },
                      ].map((metric, idx) => (
                        <div
                          key={idx}
                          className={`border-2 rounded-lg p-6 ${
                            metric.passed
                              ? 'border-green-200 dark:border-green-800 bg-green-50 dark:bg-green-900/20'
                              : 'border-orange-200 dark:border-orange-800 bg-orange-50 dark:bg-orange-900/20'
                          }`}
                        >
                          <p className="text-sm text-gray-600 dark:text-gray-400 mb-1">{metric.label}</p>
                          <p className={`text-3xl font-bold ${metric.passed ? 'text-green-600' : 'text-orange-600'}`}>
                            {metric.value}
                            {metric.unit}
                          </p>
                          <p className="text-xs text-gray-500 mt-2">Target: {metric.target}</p>
                        </div>
                      ))}
                    </div>

                    <div className="grid grid-cols-2 gap-4">
                      {[
                        { label: 'Win Rate', value: `${selected.backtest.metrics.winRate.toFixed(1)}%` },
                        { label: 'Profit Factor', value: selected.backtest.metrics.profitFactor.toFixed(2) },
                        { label: 'CAGR', value: `${selected.backtest.metrics.cagr.toFixed(1)}%` },
                        { label: 'Volatility', value: `${selected.backtest.metrics.volatility.toFixed(1)}%` },
                      ].map((metric, idx) => (
                        <div key={idx} className="bg-gray-50 dark:bg-gray-700 rounded-lg p-4">
                          <p className="text-xs text-gray-600 dark:text-gray-400 mb-1">{metric.label}</p>
                          <p className="text-2xl font-bold text-gray-900 dark:text-white">{metric.value}</p>
                        </div>
                      ))}
                    </div>
                  </>
                )}

                {activeTab === 'backtest' && !selected.backtest && (
                  <div className="flex items-center justify-center h-64 text-gray-500">
                    <p>Run backtest to see results</p>
                  </div>
                )}

                {activeTab === 'stress' && selected.stressTest && (
                  <div className="bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-lg p-6">
                    <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-6">Monte Carlo Analysis</h3>
                    <div className="grid grid-cols-2 gap-6">
                      <div>
                        <p className="text-sm text-gray-600 dark:text-gray-400 mb-1">Expected Return</p>
                        <p className="text-2xl font-bold text-blue-600">
                          {selected.stressTest.monteCarloResults.expectedReturn.toFixed(1)}%
                        </p>
                      </div>
                      <div>
                        <p className="text-sm text-gray-600 dark:text-gray-400 mb-1">Return Range</p>
                        <p className="text-2xl font-bold text-gray-900 dark:text-white">
                          [{selected.stressTest.monteCarloResults.returnRange[0].toFixed(1)}%, {selected.stressTest.monteCarloResults.returnRange[1].toFixed(1)}%]
                        </p>
                      </div>
                      <div>
                        <p className="text-sm text-gray-600 dark:text-gray-400 mb-1">Probability of Loss</p>
                        <p className="text-2xl font-bold text-red-600">
                          {(selected.stressTest.monteCarloResults.probabilityOfLoss * 100).toFixed(1)}%
                        </p>
                      </div>
                      <div>
                        <p className="text-sm text-gray-600 dark:text-gray-400 mb-1">95% Confidence Interval</p>
                        <p className="text-2xl font-bold text-gray-900 dark:text-white">
                          [{selected.stressTest.monteCarloResults.confidenceInterval[0].toFixed(1)}%, {selected.stressTest.monteCarloResults.confidenceInterval[1].toFixed(1)}%]
                        </p>
                      </div>
                    </div>
                  </div>
                )}

                {activeTab === 'stress' && !selected.stressTest && (
                  <div className="flex items-center justify-center h-64 text-gray-500">
                    <p>Run backtest to generate stress test results</p>
                  </div>
                )}

                {activeTab === 'paper' && selected.paperTrading && (
                  <div className="space-y-4">
                    <div className="grid grid-cols-4 gap-4">
                      {[
                        {
                          label: 'P&L',
                          value: `$${selected.paperTrading.currentPnL.toFixed(0)}`,
                          color: selected.paperTrading.currentPnL >= 0 ? 'green' : 'red',
                        },
                        {
                          label: 'Return',
                          value: `${selected.paperTrading.currentReturn.toFixed(1)}%`,
                          color: selected.paperTrading.currentReturn >= 0 ? 'green' : 'red',
                        },
                        {
                          label: 'Positions',
                          value: selected.paperTrading.positions.length,
                          color: 'blue',
                        },
                        {
                          label: 'Trades',
                          value: selected.paperTrading.trades,
                          color: 'blue',
                        },
                      ].map((stat, idx) => {
                        const colorClasses = {
                          green: 'bg-green-50 dark:bg-green-900/20 border border-green-200 dark:border-green-800 text-green-600',
                          red: 'bg-red-50 dark:bg-red-900/20 border border-red-200 dark:border-red-800 text-red-600',
                          blue: 'bg-blue-50 dark:bg-blue-900/20 border border-blue-200 dark:border-blue-800 text-blue-600',
                        };
                        return (
                          <div key={idx} className={`${colorClasses[stat.color as keyof typeof colorClasses]} rounded-lg p-4`}>
                            <p className="text-sm text-gray-600 dark:text-gray-400 mb-1">{stat.label}</p>
                            <p className="text-2xl font-bold">{stat.value}</p>
                          </div>
                        );
                      })}
                    </div>

                    <div className="bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-lg p-6">
                      <h4 className="font-semibold text-gray-900 dark:text-white mb-4">Open Positions</h4>
                      <div className="space-y-3">
                        {selected.paperTrading.positions.map((pos, idx) => (
                          <div key={idx} className="p-4 bg-gray-50 dark:bg-gray-700 rounded-lg flex justify-between items-center">
                            <div>
                              <p className="font-medium text-gray-900 dark:text-white">
                                {pos.symbol} - {pos.quantity} shares
                              </p>
                              <p className="text-sm text-gray-600 dark:text-gray-400">
                                Entry: ${pos.entryPrice.toFixed(2)} | Current: ${pos.currentPrice.toFixed(2)}
                              </p>
                            </div>
                            <p className={`font-semibold text-lg ${pos.pnl >= 0 ? 'text-green-600' : 'text-red-600'}`}>
                              ${pos.pnl.toFixed(0)} ({pos.pnlPercent.toFixed(1)}%)
                            </p>
                          </div>
                        ))}
                      </div>
                    </div>
                  </div>
                )}

                {activeTab === 'paper' && !selected.paperTrading && (
                  <div className="flex items-center justify-center h-64 text-gray-500">
                    <p>Start paper trading to begin live tracking</p>
                  </div>
                )}

                {activeTab === 'promote' && (
                  <div className="bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-lg p-6">
                    <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-6">Promotion Checklist</h3>
                    <div className="space-y-3">
                      {[
                        {
                          key: 'sharpeTarget',
                          label: 'Sharpe Ratio > 1.0',
                          desc: 'Risk-adjusted performance',
                          value: selected.backtest?.metrics.sharpeRatio.toFixed(2) || 'N/A',
                        },
                        {
                          key: 'maxDDTarget',
                          label: 'Max Drawdown < 20%',
                          desc: 'Capital preservation',
                          value: selected.backtest?.metrics.maxDrawdown.toFixed(1) + '%' || 'N/A',
                        },
                        {
                          key: 'paperTradingDays',
                          label: '30+ Days Paper Trading',
                          desc: 'Live market validation',
                          value: selected.paperTrading?.daysActive + ' days' || 'N/A',
                        },
                        {
                          key: 'accuracyMatch',
                          label: 'Paper Matches Backtest',
                          desc: 'Performance consistency',
                          value: 'Pending',
                        },
                        {
                          key: 'stressPassed',
                          label: 'Stress Tests Passed',
                          desc: 'Robustness under shocks',
                          value: selected.stressTest ? 'Passed' : 'Pending',
                        },
                      ].map((item) => (
                        <div
                          key={item.key}
                          className={`flex items-start gap-4 p-4 rounded-lg border-2 ${
                            selected.promotionChecklist[item.key as keyof typeof selected.promotionChecklist]
                              ? 'border-green-200 dark:border-green-800 bg-green-50 dark:bg-green-900/20'
                              : 'border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-900/20'
                          }`}
                        >
                          <div className="mt-1">
                            {selected.promotionChecklist[item.key as keyof typeof selected.promotionChecklist] ? (
                              <CheckCircle className="w-5 h-5 text-green-600" />
                            ) : (
                              <AlertTriangle className="w-5 h-5 text-red-600" />
                            )}
                          </div>
                          <div className="flex-1">
                            <p className="font-medium text-gray-900 dark:text-white">{item.label}</p>
                            <p className="text-sm text-gray-600 dark:text-gray-400 mt-0.5">{item.desc}</p>
                            <p className={`text-sm font-semibold mt-1 ${selected.promotionChecklist[item.key as keyof typeof selected.promotionChecklist] ? 'text-green-600' : 'text-gray-600 dark:text-gray-400'}`}>
                              {item.value}
                            </p>
                          </div>
                        </div>
                      ))}
                    </div>

                    <div className="mt-8 pt-6 border-t border-gray-200 dark:border-gray-700">
                      {Object.values(selected.promotionChecklist).every((v) => v) ? (
                        <button
                          onClick={() => handlePromote(selected.id)}
                          className="w-full px-4 py-3 bg-gradient-to-r from-green-600 to-green-700 text-white font-semibold rounded-lg hover:shadow-lg transition-all"
                        >
                          ✓ Deploy to Live Trading
                        </button>
                      ) : (
                        <button
                          disabled
                          className="w-full px-4 py-3 bg-gray-300 dark:bg-gray-600 text-gray-600 dark:text-gray-300 font-medium rounded-lg cursor-not-allowed"
                        >
                          Complete {Object.values(selected.promotionChecklist).filter((v) => !v).length} more checks
                        </button>
                      )}
                    </div>
                  </div>
                )}
              </div>
            </>
          )}
        </div>

        {/* RIGHT: Cache Info */}
        <div className="w-72 flex flex-col gap-4">
          <div className="bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-lg p-4">
            <h3 className="font-semibold text-gray-900 dark:text-white mb-4 text-sm flex items-center gap-2">
              <Zap className="w-4 h-4" />
              Cache Status
            </h3>
            <button
              onClick={() => {
                alphaVantageClient.clearCache();
                setError(null);
              }}
              className="w-full px-3 py-2 text-xs bg-gray-100 dark:bg-gray-700 hover:bg-gray-200 dark:hover:bg-gray-600 rounded text-gray-900 dark:text-white transition-colors"
            >
              Clear Cache
            </button>
            <p className="text-xs text-gray-600 dark:text-gray-400 mt-3">
              Caches historical data for 24h to minimize API calls and avoid rate limits.
            </p>
          </div>

          {selected && (
            <>
              <div className="bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-lg p-4">
                <h3 className="font-semibold text-gray-900 dark:text-white mb-4 text-sm">Configuration</h3>
                <div className="space-y-3 text-xs">
                  {[
                    { label: 'Capital', value: `$${selected.config.capital.toLocaleString()}` },
                    { label: 'Position Size', value: `${selected.config.positionSize}%` },
                    { label: 'Risk Limit', value: `${selected.config.riskLimit}%` },
                    { label: 'Horizon', value: `${selected.config.horizon} days` },
                  ].map((item, idx) => (
                    <div key={idx} className="flex justify-between pb-2 border-b border-gray-200 dark:border-gray-700 last:border-0">
                      <span className="text-gray-600 dark:text-gray-400">{item.label}</span>
                      <span className="font-medium text-gray-900 dark:text-white">{item.value}</span>
                    </div>
                  ))}
                </div>
              </div>
            </>
          )}
        </div>
      </div>

      {/* Backtest Config Modal */}
      {showBacktestConfig && (
        <div className="fixed inset-0 bg-black/60 flex items-center justify-center z-50 p-4">
          <div className="bg-white dark:bg-gray-900 rounded-xl shadow-2xl w-full max-w-2xl">
            <div className="flex justify-between items-center p-6 border-b border-gray-200 dark:border-gray-700">
              <h2 className="text-xl font-bold text-gray-900 dark:text-white">Run Backtest</h2>
              <button onClick={() => setShowBacktestConfig(false)} className="text-gray-500 hover:text-gray-700">
                <X className="w-6 h-6" />
              </button>
            </div>

            <div className="p-6 space-y-6">
              <div className="bg-blue-50 dark:bg-blue-900/20 border border-blue-200 dark:border-blue-800 rounded-lg p-4">
                <p className="text-sm text-blue-900 dark:text-blue-100">
                  ℹ️ Free tier: ~100 days of data. For more, upgrade your API key.
                </p>
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-2">
                  Historical Data
                </label>
                <select
                  value={backtestConfig.daysBack}
                  onChange={(e) => setBacktestConfig({ ...backtestConfig, daysBack: e.target.value })}
                  className="w-full px-4 py-2 border border-gray-300 dark:border-gray-600 rounded-lg dark:bg-gray-800 dark:text-white"
                >
                  <option value="100">~5 Months (100 days)</option>
                  <option value="250">~1 Year (250 days)</option>
                  <option value="500">~2 Years (500 days)</option>
                  <option value="1000">~4 Years (1000 days)</option>
                </select>
              </div>

              <div className="bg-gray-50 dark:bg-gray-800/50 rounded-lg p-4 border border-gray-200 dark:border-gray-700">
                <p className="text-sm text-gray-600 dark:text-gray-400">
                  <strong>What this does:</strong> Analyzes historical prices, calculates risk metrics, and runs 1000 Monte Carlo simulations.
                </p>
              </div>
            </div>

            <div className="flex gap-4 p-6 border-t border-gray-200 dark:border-gray-700">
              <button
                onClick={() => setShowBacktestConfig(false)}
                className="flex-1 px-4 py-2 border border-gray-300 dark:border-gray-600 rounded-lg text-gray-700 dark:text-gray-300 hover:bg-gray-50 dark:hover:bg-gray-800"
              >
                Cancel
              </button>
              <button
                onClick={handleRunBacktest}
                disabled={loading}
                className="flex-1 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed"
              >
                {loading ? 'Running...' : 'Run Backtest'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* New Hypothesis Modal */}
      {showNewModal && (
        <div className="fixed inset-0 bg-black/60 flex items-center justify-center z-50 p-4">
          <div className="bg-white dark:bg-gray-900 rounded-xl shadow-2xl w-full max-w-2xl max-h-[90vh] overflow-y-auto">
            <div className="sticky top-0 flex justify-between items-center p-6 border-b border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-900">
              <h2 className="text-xl font-bold text-gray-900 dark:text-white">Create New Strategy</h2>
              <button onClick={() => setShowNewModal(false)} className="text-gray-500 hover:text-gray-700">
                <X className="w-6 h-6" />
              </button>
            </div>

            <div className="p-6 space-y-6">
              <div>
                <label className="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-2">Strategy Name</label>
                <input
                  type="text"
                  value={newHypothesis.name}
                  onChange={(e) => setNewHypothesis({ ...newHypothesis, name: e.target.value })}
                  placeholder="e.g., Tech Momentum"
                  className="w-full px-4 py-2 border border-gray-300 dark:border-gray-600 rounded-lg dark:bg-gray-800 dark:text-white focus:outline-none focus:border-blue-500"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-2">Objective</label>
                <textarea
                  value={newHypothesis.objective}
                  onChange={(e) => setNewHypothesis({ ...newHypothesis, objective: e.target.value })}
                  placeholder="Trading strategy thesis..."
                  rows={3}
                  className="w-full px-4 py-2 border border-gray-300 dark:border-gray-600 rounded-lg dark:bg-gray-800 dark:text-white focus:outline-none focus:border-blue-500"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-2">Stock Symbols (comma-separated)</label>
                <input
                  type="text"
                  value={newHypothesis.symbols}
                  onChange={(e) => setNewHypothesis({ ...newHypothesis, symbols: e.target.value })}
                  placeholder="AAPL, MSFT, GOOGL"
                  className="w-full px-4 py-2 border border-gray-300 dark:border-gray-600 rounded-lg dark:bg-gray-800 dark:text-white focus:outline-none focus:border-blue-500"
                />
              </div>

              <div className="grid grid-cols-2 gap-6">
                <div>
                  <label className="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-2">Capital ($)</label>
                  <input
                    type="number"
                    value={newHypothesis.capital}
                    onChange={(e) => setNewHypothesis({ ...newHypothesis, capital: e.target.value })}
                    className="w-full px-4 py-2 border border-gray-300 dark:border-gray-600 rounded-lg dark:bg-gray-800 dark:text-white"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-2">Position Size (%)</label>
                  <input
                    type="number"
                    value={newHypothesis.positionSize}
                    onChange={(e) => setNewHypothesis({ ...newHypothesis, positionSize: e.target.value })}
                    className="w-full px-4 py-2 border border-gray-300 dark:border-gray-600 rounded-lg dark:bg-gray-800 dark:text-white"
                  />
                </div>
              </div>
            </div>

            <div className="sticky bottom-0 flex gap-4 p-6 border-t border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-900">
              <button
                onClick={() => setShowNewModal(false)}
                className="flex-1 px-4 py-2 border border-gray-300 dark:border-gray-600 rounded-lg text-gray-700 dark:text-gray-300 hover:bg-gray-50 dark:hover:bg-gray-800"
              >
                Cancel
              </button>
              <button
                onClick={handleAddHypothesis}
                disabled={!newHypothesis.name || !newHypothesis.objective || !newHypothesis.symbols}
                className="flex-1 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:bg-gray-400 disabled:cursor-not-allowed"
              >
                Create Strategy
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
