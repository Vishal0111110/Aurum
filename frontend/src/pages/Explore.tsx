import { useMemo, useState, useEffect, useCallback } from 'react';
import { apiClient } from '@/api/client';
import alphaVantageClient, { AlphaVantageSearchResult, AlphaVantageQuote } from '@/api/alphaVantageClient';
import { useAppStore } from '@/store/appStore';

type Company = {
  symbol: string;
  name: string;
  sector: string;
  description: string;
};

type FinnhubQuote = {
  c?: number;
  d?: number;
  dp?: number;
  h?: number;
  l?: number;
  o?: number;
  pc?: number;
};

type FinnhubProfile = {
  marketCapitalization?: number;
  finnhubIndustry?: string;
  ipo?: string;
  shareOutstanding?: number;
  logo?: string;
  weburl?: string;
};

type FinnhubMetric = {
  [key: string]: number | string | null | undefined;
};

type StockBundle = {
  finnhubQuote: FinnhubQuote | null;
  finnhubProfile: FinnhubProfile | null;
  finnhubMetrics: FinnhubMetric | null;
  history: any[];
  news: any[];
  alphaQuote: AlphaVantageQuote | null;
  alphaHistory: any[];
};

const FEATURED_COMPANIES: Company[] = [
  {
    symbol: 'AAPL',
    name: 'Apple',
    sector: 'Consumer Tech',
    description: 'Hardware ecosystem, services, and AI-enabled devices.'
  },
  {
    symbol: 'MSFT',
    name: 'Microsoft',
    sector: 'Enterprise Software',
    description: 'Cloud platform, AI copilots, and productivity suites.'
  },
  {
    symbol: 'AMZN',
    name: 'Amazon',
    sector: 'Commerce + Cloud',
    description: 'Retail flywheel with AWS cloud and logistics moat.'
  },
  {
    symbol: 'GOOGL',
    name: 'Alphabet',
    sector: 'Internet Services',
    description: 'Search, YouTube, and cloud AI infrastructure.'
  },
  {
    symbol: 'JPM',
    name: 'JPMorgan Chase',
    sector: 'Financials',
    description: 'Global banking platform with diversified revenue.'
  }
];

const RANGE_OPTIONS = [
  { label: '1M', value: '1M', points: 21 },
  { label: '3M', value: '3M', points: 63 },
  { label: '6M', value: '6M', points: 126 },
  { label: '1Y', value: '1Y', points: 252 }
];

const formatNumber = (value?: number, digits = 2) => {
  if (value === null || value === undefined || Number.isNaN(value)) return 'N/A';
  return value.toLocaleString(undefined, { maximumFractionDigits: digits });
};

const formatCurrency = (value?: number, digits = 2) => {
  if (value === null || value === undefined || Number.isNaN(value)) return 'N/A';
  return `$${value.toLocaleString(undefined, { maximumFractionDigits: digits })}`;
};

const formatMarketCap = (value?: number) => {
  if (!value) return 'N/A';
  const billions = value / 1_000_000_000;
  if (billions >= 1000) return `${formatNumber(billions / 1000, 2)}T`;
  return `${formatNumber(billions, 2)}B`;
};

const sliceHistory = (history: any[], points: number) => {
  if (!history || history.length === 0) return [];
  if (history.length <= points) return history;
  return history.slice(history.length - points);
};

const calculateReturn = (history: any[]) => {
  if (!history || history.length < 2) return null;
  const first = history[0]?.close;
  const last = history[history.length - 1]?.close;
  if (!first || !last) return null;
  return ((last - first) / first) * 100;
};

const storageKey = 'aurum_explore_watchlist';
const cacheKeyPrefix = 'aurum_explore_cache';
const cacheTtlMs = 12 * 60 * 60 * 1000;

const getStoredWatchlist = () => {
  try {
    const raw = localStorage.getItem(storageKey);
    if (!raw) return [] as string[];
    const parsed = JSON.parse(raw) as string[];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [] as string[];
  }
};

const setStoredWatchlist = (list: string[]) => {
  try {
    localStorage.setItem(storageKey, JSON.stringify(list));
  } catch {
    // ignore storage errors
  }
};

const getCachedBundle = (symbol: string): StockBundle | null => {
  try {
    const raw = localStorage.getItem(`${cacheKeyPrefix}:${symbol}`);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as { value: StockBundle; expiresAt: number };
    if (parsed.expiresAt > Date.now()) return parsed.value;
    localStorage.removeItem(`${cacheKeyPrefix}:${symbol}`);
    return null;
  } catch {
    return null;
  }
};

const setCachedBundle = (symbol: string, value: StockBundle) => {
  try {
    localStorage.setItem(
      `${cacheKeyPrefix}:${symbol}`,
      JSON.stringify({ value, expiresAt: Date.now() + cacheTtlMs })
    );
  } catch {
    // ignore storage errors
  }
};

const hasHistory = (bundle: StockBundle | null | undefined) => {
  if (!bundle) return false;
  return (bundle.history && bundle.history.length > 0) || (bundle.alphaHistory && bundle.alphaHistory.length > 0);
};

const FINNHUB_API_KEY = 'd6239ghr01qgcobred40d6239ghr01qgcobred4g';

const finnhubRequest = async (path: string) => {
  const url = `https://finnhub.io/api/v1/${path}${path.includes('?') ? '&' : '?'}token=${FINNHUB_API_KEY}`;
  const response = await fetch(url);
  if (!response.ok) {
    throw new Error(`Finnhub request failed: ${response.status}`);
  }
  return response.json();
};

const getFinnhubQuote = async (symbol: string): Promise<FinnhubQuote> => {
  return finnhubRequest(`quote?symbol=${encodeURIComponent(symbol)}`);
};

const getFinnhubProfile = async (symbol: string): Promise<FinnhubProfile> => {
  return finnhubRequest(`stock/profile2?symbol=${encodeURIComponent(symbol)}`);
};

const getFinnhubMetrics = async (symbol: string): Promise<FinnhubMetric> => {
  const data = await finnhubRequest(`stock/metric?symbol=${encodeURIComponent(symbol)}&metric=all`);
  return data?.metric || {};
};

export default function Explore() {
  const setPortfolio = useAppStore((state) => state.setPortfolio);
  const [query, setQuery] = useState('');
  const [selectedSymbol, setSelectedSymbol] = useState<string>('AAPL');
  const [activeRange, setActiveRange] = useState<string>('3M');
  const [loadingSymbol, setLoadingSymbol] = useState(false);
  const [stockBundle, setStockBundle] = useState<StockBundle | null>(null);
  const [bundleCache, setBundleCache] = useState<Record<string, StockBundle>>({});
  const [compareList, setCompareList] = useState<string[]>(['AAPL', 'MSFT']);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [searchResults, setSearchResults] = useState<AlphaVantageSearchResult[]>([]);
  const [searchLoading, setSearchLoading] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);
  const [customCompanies, setCustomCompanies] = useState<Record<string, Company>>({});
  const [watchlist, setWatchlist] = useState<string[]>(() => getStoredWatchlist());
  const [liveNews, setLiveNews] = useState<any[]>([]);
  const [newsLoading, setNewsLoading] = useState(false);
  const [newsError, setNewsError] = useState<string | null>(null);
  const [buyQuantity, setBuyQuantity] = useState('');
  const [showBuyConfirm, setShowBuyConfirm] = useState(false);
  const [buyError, setBuyError] = useState<string | null>(null);
  const [buyLoading, setBuyLoading] = useState(false);

  const allCompanies = useMemo(() => {
    const combined = [...FEATURED_COMPANIES, ...Object.values(customCompanies)];
    const unique = new Map<string, Company>();
    combined.forEach((company) => {
      if (!unique.has(company.symbol)) unique.set(company.symbol, company);
    });
    return Array.from(unique.values());
  }, [customCompanies]);

  const filteredCompanies = useMemo(() => {
    if (!query.trim()) return allCompanies;
    const lower = query.toLowerCase();
    return allCompanies.filter((company) =>
      company.name.toLowerCase().includes(lower) ||
      company.symbol.toLowerCase().includes(lower) ||
      company.sector.toLowerCase().includes(lower)
    );
  }, [query, allCompanies]);

  const ensureSymbolLoaded = useCallback(
    async (symbol: string, { setActive }: { setActive: boolean }) => {
      const inMemory = bundleCache[symbol];
      if (inMemory && hasHistory(inMemory)) {
        if (setActive) setStockBundle(inMemory);
        return;
      }

      const cached = getCachedBundle(symbol);
      if (cached && hasHistory(cached)) {
        setBundleCache((prev) => ({ ...prev, [symbol]: cached }));
        if (setActive) setStockBundle(cached);
        return;
      }

      try {
        setErrorMessage(null);
        if (setActive) setLoadingSymbol(true);
        const [finnhubQuote, finnhubProfile, finnhubMetrics, history, news, alphaQuote, alphaHistory] = await Promise.all([
          getFinnhubQuote(symbol),
          getFinnhubProfile(symbol),
          getFinnhubMetrics(symbol),
          apiClient.getHistoricalQuotes(symbol),
          apiClient.getNewsForSymbol(symbol).catch(() => []),
          alphaVantageClient.getQuote(symbol).catch(() => null),
          alphaVantageClient.getDailyData(symbol, 'compact').catch(() => [])
        ]);

        const bundle = {
          finnhubQuote,
          finnhubProfile,
          finnhubMetrics,
          history: history || [],
          news: news || [],
          alphaQuote,
          alphaHistory: alphaHistory || []
        };
        setBundleCache((prev) => ({ ...prev, [symbol]: bundle }));
        setCachedBundle(symbol, bundle);
        if (setActive) setStockBundle(bundle);
      } catch (error) {
        console.error('Failed to load symbol data:', error);
        setErrorMessage('Live market data is temporarily unavailable. Please try again.');
      } finally {
        if (setActive) setLoadingSymbol(false);
      }
    },
    [bundleCache]
  );

  const refreshPortfolio = useCallback(async () => {
    try {
      const portfolioData = await apiClient.getPortfolio();
      const positionsResponse = await apiClient.getPositions();
      const positionsData = positionsResponse?.value || positionsResponse || [];

      const positions = positionsData.map((pos: any) => ({
        id: pos.positionId,
        symbol: pos.ticker,
        quantity: Number(pos.quantity),
        entryPrice: Number(pos.avgCost),
        currentPrice: Number(pos.currentPrice),
        costBasis: Number(pos.totalCost),
        unrealizedPnL: Number(pos.unrealizedPnL),
        unrealizedPnLPercent: Number(pos.returnPercentage),
        riskScore: 0,
        assetType: pos.assetType,
        exchange: ''
      }));

      const transformedPortfolio = {
        totalValue: Number(portfolioData.totalMarketValue) || 0,
        cash: 0,
        buyingPower: 0,
        marginUsed: 0,
        maintenanceMargin: 0,
        todayPnL: Number(portfolioData.unrealizedPnL) || 0,
        todayPnLPercent: Number(portfolioData.returnPercentage) || 0,
        riskScore: 0,
        positions
      };

      setPortfolio(transformedPortfolio);
    } catch (error) {
      console.error('Failed to refresh portfolio:', error);
    }
  }, [setPortfolio]);

  useEffect(() => {
    ensureSymbolLoaded(selectedSymbol, { setActive: true });
  }, [selectedSymbol, ensureSymbolLoaded]);

  useEffect(() => {
    setBuyQuantity('');
    setBuyError(null);
    setShowBuyConfirm(false);
  }, [selectedSymbol]);

  useEffect(() => {
    FEATURED_COMPANIES.forEach((company) => {
      ensureSymbolLoaded(company.symbol, { setActive: false });
    });
  }, [ensureSymbolLoaded]);

  useEffect(() => {
    compareList.forEach((symbol) => {
      ensureSymbolLoaded(symbol, { setActive: false });
    });
  }, [compareList, ensureSymbolLoaded]);

  useEffect(() => {
    watchlist.forEach((symbol) => {
      ensureSymbolLoaded(symbol, { setActive: false });
    });
    setStoredWatchlist(watchlist);
  }, [watchlist, ensureSymbolLoaded]);

  useEffect(() => {
    const symbols = watchlist.length > 0 ? watchlist : [selectedSymbol];
    if (symbols.length === 0) return;

    setNewsLoading(true);
    setNewsError(null);
    apiClient.getLiveNews(symbols, 6)
      .then((data) => setLiveNews(Array.isArray(data) ? data : []))
      .catch((error) => {
        console.error('Failed to load live news:', error);
        setNewsError('Unable to load live news right now.');
      })
      .finally(() => setNewsLoading(false));
  }, [watchlist, selectedSymbol]);

  useEffect(() => {
    const trimmed = query.trim();
    if (trimmed.length < 2) {
      setSearchLoading(false);
      setSearchResults([]);
      setSearchError(null);
      return;
    }

    setSearchLoading(true);
    setSearchError(null);
    const handle = setTimeout(async () => {
      try {
        const results = await alphaVantageClient.searchSymbols(trimmed);
        setSearchResults(results.slice(0, 6));
      } catch (error) {
        console.error('Alpha Vantage search failed:', error);
        setSearchError('Unable to fetch search results.');
      } finally {
        setSearchLoading(false);
      }
    }, 400);

    return () => clearTimeout(handle);
  }, [query]);

  const activeCompany = allCompanies.find((company) => company.symbol === selectedSymbol);
  const displayPrice = stockBundle?.finnhubQuote?.c ?? stockBundle?.alphaQuote?.price;
  const historyRange = useMemo(() => {
    const points = RANGE_OPTIONS.find((range) => range.value === activeRange)?.points ?? 63;
    const fallback = stockBundle?.history?.length ? stockBundle.history : stockBundle?.alphaHistory || [];
    return sliceHistory(fallback, points);
  }, [stockBundle?.history, stockBundle?.alphaHistory, activeRange]);


  const rangeReturn = useMemo(() => calculateReturn(historyRange), [historyRange]);

  const handleCompareToggle = (symbol: string) => {
    setCompareList((prev) => {
      if (prev.includes(symbol)) {
        return prev.filter((item) => item !== symbol);
      }
      if (prev.length >= 4) {
        return prev;
      }
      return [...prev, symbol];
    });
  };

  const handleSelectCompany = (company: Company) => {
    setCustomCompanies((prev) => ({
      ...prev,
      [company.symbol]: company
    }));
    setSelectedSymbol(company.symbol);
  };

  const handleSelectSearchResult = (result: AlphaVantageSearchResult) => {
    const company: Company = {
      symbol: result.symbol,
      name: result.name || result.symbol,
      sector: result.region || result.type || 'Global',
      description: `${result.type || 'Equity'} · ${result.region || 'Global'}${result.currency ? ` · ${result.currency}` : ''}`
    };
    handleSelectCompany(company);
  };

  const handleWatchlistToggle = (symbol: string) => {
    setWatchlist((prev) => {
      if (prev.includes(symbol)) return prev.filter((item) => item !== symbol);
      return [...prev, symbol].slice(0, 12);
    });
  };

  const handleBuyOpen = () => {
    if (!buyQuantity || Number(buyQuantity) <= 0) {
      setBuyError('Enter a valid quantity to buy.');
      return;
    }
    setBuyError(null);
    setShowBuyConfirm(true);
  };

  const handleBuyConfirm = async () => {
    if (!buyQuantity || Number(buyQuantity) <= 0) {
      setBuyError('Enter a valid quantity to buy.');
      return;
    }

    setBuyLoading(true);
    setBuyError(null);
    try {
      const priceData = await apiClient.refreshPriceFromYahoo(selectedSymbol.toUpperCase());
      const currentPrice = priceData?.price || 0;
      if (!currentPrice || currentPrice <= 0) {
        throw new Error(`Invalid price received for ${selectedSymbol}`);
      }

      await apiClient.addPosition({
        ticker: selectedSymbol.toUpperCase(),
        quantity: Number(buyQuantity),
        price: currentPrice,
        assetType: 'STOCK',
        exchange: 'NASDAQ'
      });

      apiClient.createDecision({
        symbol: selectedSymbol.toUpperCase(),
        action: 'BUY',
        intent: 'Added from Explore',
        outcome: 'PENDING',
        riskScore: 50
      }).catch(() => undefined);

      setShowBuyConfirm(false);
      setBuyQuantity('');
      await refreshPortfolio();
    } catch (error: any) {
      console.error('Failed to buy position:', error);
      const errorMessage = error?.response?.data?.message || error.message || 'Failed to add position.';
      setBuyError(errorMessage);
    } finally {
      setBuyLoading(false);
    }
  };

  const watchlistItems = watchlist.map((symbol) => ({
    symbol,
    company: allCompanies.find((company) => company.symbol === symbol),
    bundle: bundleCache[symbol]
  }));

  const compareItems = compareList.map((symbol) => ({
    symbol,
    company: allCompanies.find((company) => company.symbol === symbol),
    bundle: bundleCache[symbol]
  }));

  return (
    <div className="h-full flex flex-col gap-5 p-5 overflow-auto">
      <div className="flex flex-col gap-4">
        <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white">Explore</h1>
            <p className="text-sm text-gray-500 dark:text-gray-400">
              Discover famous companies, live Finnhub market data, and build a compare list.
            </p>
          </div>
          <div className="flex items-center gap-2 text-xs text-gray-500 dark:text-gray-400">
            <span className="h-2.5 w-2.5 rounded-full bg-emerald-400"></span>
            Live market data from Finnhub
          </div>
        </div>

        <div className="flex flex-col md:flex-row md:items-center gap-3">
          <div className="flex-1">
            <input
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder="Search Apple, NVIDIA, or type a ticker..."
              className="w-full px-4 py-2 text-sm border border-gray-200/80 dark:border-gray-700/80 rounded-lg bg-white/90 dark:bg-gray-800/80 text-gray-700 dark:text-gray-200 shadow-sm focus:outline-none focus:ring-2 focus:ring-red-500/30"
            />
          </div>
          <div className="flex items-center gap-2 text-xs text-gray-500 dark:text-gray-400">
            Compare up to 4 companies at once
          </div>
        </div>
      </div>

      {(searchLoading || searchResults.length > 0 || searchError) && (
        <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
          <div className="flex items-center justify-between mb-2">
            <h3 className="text-sm font-semibold text-gray-900 dark:text-white">Search Results</h3>
            <span className="text-[11px] uppercase tracking-wide text-gray-400">Alpha Vantage</span>
          </div>
          {searchLoading && (
            <div className="text-xs text-gray-500">Searching tickers...</div>
          )}
          {searchError && (
            <div className="text-xs text-red-500">{searchError}</div>
          )}
          {!searchLoading && !searchError && searchResults.length === 0 && query.trim().length >= 2 && (
            <div className="text-xs text-gray-500">No results found.</div>
          )}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-2">
            {searchResults.map((result) => (
              <button
                key={`${result.symbol}-${result.region}`}
                onClick={() => handleSelectSearchResult(result)}
                className="text-left border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3 hover:border-red-500/50 transition-colors"
              >
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-sm font-semibold text-gray-900 dark:text-white">{result.symbol}</p>
                    <p className="text-xs text-gray-500 dark:text-gray-400">{result.name}</p>
                  </div>
                  <div className="text-[11px] text-gray-400">
                    {result.region || result.type || 'Global'}
                  </div>
                </div>
              </button>
            ))}
          </div>
        </div>
      )}

      {errorMessage && (
        <div className="bg-red-50 dark:bg-red-500/10 border border-red-200/70 dark:border-red-500/30 rounded-lg p-3 text-xs text-red-600 dark:text-red-300">
          {errorMessage}
        </div>
      )}

      <div className="grid grid-cols-1 xl:grid-cols-[320px_1fr] gap-5">
        <div className="space-y-4">
          <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-sm font-semibold text-gray-900 dark:text-white">Famous Companies</h2>
              <span className="text-[11px] uppercase tracking-wide text-gray-400">Live</span>
            </div>
            <div className="space-y-3">
              {filteredCompanies.map((company) => {
                const cached = bundleCache[company.symbol];
                const lastPrice = cached?.finnhubQuote?.c ?? cached?.alphaQuote?.price;
                const changePercent = cached?.finnhubQuote?.dp ?? cached?.alphaQuote?.changePercent;
                const isSelected = selectedSymbol === company.symbol;
                return (
                  <button
                    key={company.symbol}
                    onClick={() => handleSelectCompany(company)}
                    className={`w-full text-left border rounded-lg p-3 transition-colors ${
                      isSelected
                        ? 'border-red-500/60 bg-red-50/70 dark:bg-red-500/10'
                        : 'border-gray-200/70 dark:border-gray-700/70 bg-white/70 dark:bg-gray-900/30 hover:border-red-500/40'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <div>
                        <p className="text-sm font-semibold text-gray-900 dark:text-white">{company.name}</p>
                        <p className="text-xs text-gray-500 dark:text-gray-400">{company.symbol} · {company.sector}</p>
                      </div>
                      <div className="text-right">
                        <p className="text-sm font-semibold text-gray-900 dark:text-white">
                          {lastPrice ? formatCurrency(lastPrice) : '—'}
                        </p>
                        <p className={`text-xs ${
                          changePercent === undefined
                            ? 'text-gray-400'
                            : changePercent >= 0
                              ? 'text-emerald-600 dark:text-emerald-400'
                              : 'text-red-500 dark:text-red-400'
                        }`}>
                          {changePercent === undefined ? 'Loading' : `${changePercent >= 0 ? '+' : ''}${formatNumber(changePercent)}%`}
                        </p>
                      </div>
                    </div>
                    <p className="text-xs text-gray-500 dark:text-gray-400 mt-2">
                      {company.description}
                    </p>
                    <div className="flex items-center gap-2 mt-3">
                      <button
                        onClick={(event) => {
                          event.stopPropagation();
                          handleCompareToggle(company.symbol);
                        }}
                        className={`px-3 py-1.5 rounded-full text-[11px] font-semibold uppercase tracking-wide border ${
                          compareList.includes(company.symbol)
                            ? 'bg-gray-900 text-white border-gray-900'
                            : 'bg-white/80 dark:bg-gray-900/40 text-gray-600 dark:text-gray-200 border-gray-200/70 dark:border-gray-700/70'
                        }`}
                      >
                        {compareList.includes(company.symbol) ? 'Compared' : 'Compare'}
                      </button>
                      <button
                        onClick={(event) => {
                          event.stopPropagation();
                          handleWatchlistToggle(company.symbol);
                        }}
                        className={`px-3 py-1.5 rounded-full text-[11px] font-semibold uppercase tracking-wide border ${
                          watchlist.includes(company.symbol)
                            ? 'bg-red-600 text-white border-red-600'
                            : 'bg-white/80 dark:bg-gray-900/40 text-gray-600 dark:text-gray-200 border-gray-200/70 dark:border-gray-700/70'
                        }`}
                      >
                        {watchlist.includes(company.symbol) ? 'Watching' : 'Watch'}
                      </button>
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
            <div className="flex items-center justify-between mb-3">
              <h3 className="text-sm font-semibold text-gray-900 dark:text-white">Compare List</h3>
              <span className="text-[11px] uppercase tracking-wide text-gray-400">{compareList.length}/4</span>
            </div>
            <div className="space-y-2">
              {compareItems.map((item) => {
                const price = item.bundle?.finnhubQuote?.c ?? item.bundle?.alphaQuote?.price;
                const change = item.bundle?.finnhubQuote?.dp ?? item.bundle?.alphaQuote?.changePercent;
                return (
                  <div key={item.symbol} className="flex items-center justify-between text-xs text-gray-600 dark:text-gray-300">
                    <button
                      onClick={() => setSelectedSymbol(item.symbol)}
                      className="text-left"
                    >
                      <div className="font-semibold text-gray-900 dark:text-white">{item.company?.name || item.symbol}</div>
                      <div className="text-[11px] text-gray-500 dark:text-gray-400">{item.symbol}</div>
                    </button>
                    <div className="text-right">
                      <div className="font-semibold">{price ? formatCurrency(price) : '—'}</div>
                      <div className={change === undefined ? 'text-gray-400' : change >= 0 ? 'text-emerald-600' : 'text-red-500'}>
                        {change === undefined ? 'Loading' : `${change >= 0 ? '+' : ''}${formatNumber(change)}%`}
                      </div>
                    </div>
                  </div>
                );
              })}
              {compareList.length === 0 && (
                <div className="text-xs text-gray-500">Add companies to compare key metrics.</div>
              )}
            </div>
          </div>
        </div>

        <div className="space-y-5">
          <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-5">
            <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-3 mb-4">
              <div>
                <h2 className="text-lg font-semibold text-gray-900 dark:text-white">
                  {activeCompany?.name || selectedSymbol}
                </h2>
                <p className="text-xs text-gray-500 dark:text-gray-400">
                  {activeCompany?.sector || 'Equity'} · {selectedSymbol}
                </p>
              </div>
              <div className="flex items-center gap-2">
                {RANGE_OPTIONS.map((range) => (
                  <button
                    key={range.value}
                    onClick={() => setActiveRange(range.value)}
                    className={`px-3 py-1.5 rounded-full text-xs font-semibold uppercase tracking-wide transition-colors border ${
                      activeRange === range.value
                        ? 'bg-red-600 text-white border-red-600'
                        : 'bg-white/80 dark:bg-gray-900/40 text-gray-600 dark:text-gray-300 border-gray-200/70 dark:border-gray-700/70'
                    }`}
                  >
                    {range.label}
                  </button>
                ))}
              </div>
            </div>

            {loadingSymbol ? (
              <div className="flex items-center justify-center h-64 text-sm text-gray-500">Loading live data...</div>
            ) : (
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
                <div className="lg:col-span-2">
                  {historyRange.length > 0 ? (
                    <div className="h-64 relative">
                      <svg className="w-full h-full" viewBox="0 0 800 260" preserveAspectRatio="none">
                        <defs>
                          <linearGradient id="explorePriceGradient" x1="0%" y1="0%" x2="0%" y2="100%">
                            <stop offset="0%" stopColor="#ef4444" stopOpacity="0.3" />
                            <stop offset="100%" stopColor="#ef4444" stopOpacity="0.0" />
                          </linearGradient>
                        </defs>
                        <polyline
                          fill="url(#explorePriceGradient)"
                          stroke="none"
                          points={historyRange
                            .map((point, i) => {
                              const x = (i / (historyRange.length - 1)) * 800;
                              const prices = historyRange.map((item) => item.close || 0);
                              const maxVal = Math.max(...prices);
                              const minVal = Math.min(...prices);
                              const range = maxVal - minVal || 1;
                              const y = 260 - ((point.close - minVal) / range) * 230;
                              return `${x},${y}`;
                            })
                            .concat(['800,260', '0,260'])
                            .join(' ')}
                        />
                        <polyline
                          fill="none"
                          stroke="#ef4444"
                          strokeWidth="2"
                          points={historyRange
                            .map((point, i) => {
                              const x = (i / (historyRange.length - 1)) * 800;
                              const prices = historyRange.map((item) => item.close || 0);
                              const maxVal = Math.max(...prices);
                              const minVal = Math.min(...prices);
                              const range = maxVal - minVal || 1;
                              const y = 260 - ((point.close - minVal) / range) * 230;
                              return `${x},${y}`;
                            })
                            .join(' ')}
                        />
                      </svg>
                      <div className="flex justify-between text-xs text-gray-500 mt-2">
                        <span>{historyRange[0]?.date || 'Start'}</span>
                        <span>Today</span>
                      </div>
                    </div>
                  ) : (
                    <div className="h-64 flex items-center justify-center text-sm text-gray-500 text-center px-6">
                      No historical data available for this symbol.
                    </div>
                  )}
                </div>

                <div className="space-y-3">
                  {(() => {
                    const finnhubPrice = stockBundle?.finnhubQuote?.c;
                    const finnhubChange = stockBundle?.finnhubQuote?.d;
                    const finnhubChangePercent = stockBundle?.finnhubQuote?.dp;
                    const alphaPrice = stockBundle?.alphaQuote?.price;
                    const alphaChange = stockBundle?.alphaQuote?.change;
                    const alphaChangePercent = stockBundle?.alphaQuote?.changePercent;
                    const displayPrice = finnhubPrice ?? alphaPrice;
                    const displayChange = finnhubPrice !== undefined ? finnhubChange : alphaChange;
                    const displayChangePercent = finnhubPrice !== undefined ? finnhubChangePercent : alphaChangePercent;

                    return (
                      <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                        <p className="text-xs uppercase tracking-wide text-gray-500 dark:text-gray-400">Current Price</p>
                        <p className="text-xl font-semibold text-gray-900 dark:text-white mt-1">
                          {formatCurrency(displayPrice)}
                        </p>
                        <p className={`text-xs mt-1 ${
                          (displayChange || 0) >= 0
                            ? 'text-emerald-600 dark:text-emerald-400'
                            : 'text-red-500 dark:text-red-400'
                        }`}>
                          {displayChange !== undefined
                            ? `${displayChange >= 0 ? '+' : ''}${formatNumber(displayChange)} `
                            : '—'}
                          {displayChangePercent !== undefined
                            ? `(${displayChangePercent >= 0 ? '+' : ''}${formatNumber(displayChangePercent)}%)`
                            : ''}
                        </p>
                      </div>
                    );
                  })()}
                  <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                    <p className="text-xs uppercase tracking-wide text-gray-500 dark:text-gray-400">{activeRange} Return</p>
                    <p className={`text-lg font-semibold mt-1 ${
                      rangeReturn === null
                        ? 'text-gray-400'
                        : rangeReturn >= 0
                          ? 'text-emerald-600 dark:text-emerald-400'
                          : 'text-red-500 dark:text-red-400'
                    }`}>
                      {rangeReturn === null ? '—' : `${rangeReturn >= 0 ? '+' : ''}${formatNumber(rangeReturn)}%`}
                    </p>
                    <p className="text-xs text-gray-500 dark:text-gray-400">Based on close prices</p>
                  </div>
                  <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                    <p className="text-xs uppercase tracking-wide text-gray-500 dark:text-gray-400">Market Cap</p>
                    <p className="text-lg font-semibold text-gray-900 dark:text-white mt-1">
                      {formatMarketCap(stockBundle?.finnhubProfile?.marketCapitalization ? stockBundle.finnhubProfile.marketCapitalization * 1_000_000 : undefined)}
                    </p>
                    <p className="text-xs text-gray-500 dark:text-gray-400">Market capitalization</p>
                  </div>
                  <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                    <p className="text-xs uppercase tracking-wide text-gray-500 dark:text-gray-400">Buy this stock</p>
                    <div className="flex items-center gap-2 mt-2">
                      <input
                        type="number"
                        min="1"
                        step="1"
                        value={buyQuantity}
                        onChange={(event) => setBuyQuantity(event.target.value)}
                        placeholder="Quantity"
                        className="w-full px-3 py-2 text-sm border border-gray-200/80 dark:border-gray-700/80 rounded-lg bg-white/90 dark:bg-gray-900/40 text-gray-700 dark:text-gray-200 focus:outline-none focus:ring-2 focus:ring-red-500/20"
                      />
                      <button
                        onClick={handleBuyOpen}
                        disabled={!displayPrice || buyLoading}
                        className="px-4 py-2 rounded-lg text-xs font-semibold uppercase tracking-wide border transition-colors bg-red-600 text-white border-red-600 disabled:opacity-50 disabled:cursor-not-allowed"
                      >
                        Buy
                      </button>
                    </div>
                    <div className="flex items-center justify-between text-[11px] text-gray-500 dark:text-gray-400 mt-2">
                      <span>Est. cost</span>
                      <span>
                        {displayPrice && buyQuantity
                          ? formatCurrency(displayPrice * Number(buyQuantity))
                          : '—'}
                      </span>
                    </div>
                    {buyError && (
                      <p className="text-[11px] text-red-500 mt-2">{buyError}</p>
                    )}
                  </div>
                  <button
                    onClick={() => handleCompareToggle(selectedSymbol)}
                    className={`w-full px-4 py-2 rounded-lg text-xs font-semibold uppercase tracking-wide border transition-colors ${
                      compareList.includes(selectedSymbol)
                        ? 'bg-gray-900 text-white border-gray-900'
                        : 'bg-white/80 dark:bg-gray-900/40 text-gray-700 dark:text-gray-200 border-gray-200/70 dark:border-gray-700/70 hover:border-red-500/60'
                    }`}
                  >
                    {compareList.includes(selectedSymbol) ? 'Remove from Compare' : 'Add to Compare'}
                  </button>
                  <button
                    onClick={() => handleWatchlistToggle(selectedSymbol)}
                    className={`w-full px-4 py-2 rounded-lg text-xs font-semibold uppercase tracking-wide border transition-colors ${
                      watchlist.includes(selectedSymbol)
                        ? 'bg-red-600 text-white border-red-600'
                        : 'bg-white/80 dark:bg-gray-900/40 text-gray-700 dark:text-gray-200 border-gray-200/70 dark:border-gray-700/70 hover:border-red-500/60'
                    }`}
                  >
                    {watchlist.includes(selectedSymbol) ? 'Remove from Watchlist' : 'Add to Watchlist'}
                  </button>
                  {watchlist.length >= 12 && !watchlist.includes(selectedSymbol) && (
                    <p className="text-[11px] text-gray-500">Watchlist is full. Remove one to add.</p>
                  )}
                  {compareList.length >= 4 && !compareList.includes(selectedSymbol) && (
                    <p className="text-[11px] text-gray-500">Compare list is full. Remove one to add.</p>
                  )}
                </div>
              </div>
            )}
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
            <div className="lg:col-span-2 bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
              <div className="flex items-center justify-between mb-3">
                <h3 className="text-sm font-semibold text-gray-900 dark:text-white">Key Metrics</h3>
                <span className="text-[11px] uppercase tracking-wide text-gray-400">Live</span>
              </div>
              <div className="grid grid-cols-2 md:grid-cols-3 gap-3 text-xs">
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">Day High</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {formatCurrency(stockBundle?.finnhubQuote?.h)}
                  </p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">Day Low</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {formatCurrency(stockBundle?.finnhubQuote?.l)}
                  </p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">Open</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {formatCurrency(stockBundle?.finnhubQuote?.o)}
                  </p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">Prev Close</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {formatCurrency(stockBundle?.finnhubQuote?.pc)}
                  </p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">52W High</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {formatCurrency(Number(stockBundle?.finnhubMetrics?.['52WeekHigh']))}
                  </p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">52W Low</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {formatCurrency(Number(stockBundle?.finnhubMetrics?.['52WeekLow']))}
                  </p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">P/E (TTM)</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {formatNumber(Number(stockBundle?.finnhubMetrics?.['peTTM']))}
                  </p>
                  <p className="text-[11px] text-gray-500 dark:text-gray-400">Trailing twelve months</p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">EPS (TTM)</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {formatNumber(Number(stockBundle?.finnhubMetrics?.['epsTTM']))}
                  </p>
                  <p className="text-[11px] text-gray-500 dark:text-gray-400">Earnings per share</p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">Dividend Yield</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {formatNumber(Number(stockBundle?.finnhubMetrics?.['dividendYieldIndicatedAnnual']))}%
                  </p>
                  <p className="text-[11px] text-gray-500 dark:text-gray-400">Indicated annual</p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">Industry</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {stockBundle?.finnhubProfile?.finnhubIndustry || 'N/A'}
                  </p>
                  <p className="text-[11px] text-gray-500 dark:text-gray-400">Finnhub classification</p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">IPO Date</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {stockBundle?.finnhubProfile?.ipo || 'N/A'}
                  </p>
                  <p className="text-[11px] text-gray-500 dark:text-gray-400">Listing year</p>
                </div>
                <div className="bg-white/70 dark:bg-gray-900/40 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                  <p className="text-gray-500">Shares Outstanding (M)</p>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">
                    {formatNumber(stockBundle?.finnhubProfile?.shareOutstanding)}
                  </p>
                  <p className="text-[11px] text-gray-500 dark:text-gray-400">Latest reported</p>
                </div>
              </div>
            </div>

            <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
              <div className="flex items-center justify-between mb-3">
                <h3 className="text-sm font-semibold text-gray-900 dark:text-white">Compare Snapshot</h3>
                <span className="text-[11px] uppercase tracking-wide text-gray-400">Top 4</span>
              </div>
              <div className="space-y-2">
                <div className="grid grid-cols-4 text-[11px] text-gray-400 uppercase tracking-wide">
                  <span>Symbol</span>
                  <span className="text-right">Price</span>
                  <span className="text-right">1M</span>
                  <span className="text-right">Mkt Cap</span>
                </div>
                {compareItems.map((item) => {
                  const history = item.bundle?.history?.length ? item.bundle.history : item.bundle?.alphaHistory || [];
                  const range = sliceHistory(history, 21);
                  const ret = calculateReturn(range);
                  const price = item.bundle?.finnhubQuote?.c ?? item.bundle?.alphaQuote?.price;
                  const marketCap = item.bundle?.finnhubProfile?.marketCapitalization
                    ? item.bundle.finnhubProfile.marketCapitalization * 1_000_000
                    : undefined;
                  return (
                    <div key={item.symbol} className="grid grid-cols-4 items-center text-xs text-gray-600 dark:text-gray-300">
                      <div>
                        <p className="font-semibold text-gray-900 dark:text-white">{item.symbol}</p>
                        <p className="text-[11px] text-gray-500 dark:text-gray-400">{item.company?.name || '—'}</p>
                      </div>
                      <div className="text-right font-semibold">{price ? formatCurrency(price) : '—'}</div>
                      <div className={`text-right font-semibold ${
                        ret === null
                          ? 'text-gray-400'
                          : ret >= 0
                            ? 'text-emerald-600'
                            : 'text-red-500'
                      }`}>
                        {ret === null ? '—' : `${ret >= 0 ? '+' : ''}${formatNumber(ret)}%`}
                      </div>
                      <div className="text-right font-semibold text-gray-900 dark:text-white">
                        {formatMarketCap(marketCap)}
                      </div>
                    </div>
                  );
                })}
                {compareItems.length === 0 && (
                  <p className="text-xs text-gray-500">No companies selected.</p>
                )}
              </div>
            </div>
          </div>

          <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
            <div className="flex items-center justify-between mb-3">
              <h3 className="text-sm font-semibold text-gray-900 dark:text-white">Live News</h3>
              <span className="text-[11px] uppercase tracking-wide text-gray-400">MarketAux</span>
            </div>
            <div className="space-y-3">
              {newsLoading && (
                <div className="text-xs text-gray-500">Loading live news...</div>
              )}
              {newsError && (
                <div className="text-xs text-red-500">{newsError}</div>
              )}
              {!newsLoading && !newsError && liveNews.slice(0, 6).map((item, index) => (
                <a
                  key={`${item.id || item.datetime || index}`}
                  href={item.url}
                  target="_blank"
                  rel="noreferrer"
                  className="block border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3 hover:border-red-500/50 transition-colors"
                >
                  <div className="flex items-center justify-between text-xs text-gray-500 dark:text-gray-400 mb-1">
                    <span>{item.source || item.publisher || 'News'}</span>
                    <span>{item.published_at ? new Date(item.published_at).toLocaleDateString() : item.datetime ? new Date(item.datetime * 1000).toLocaleDateString() : '—'}</span>
                  </div>
                  <p className="text-sm font-semibold text-gray-900 dark:text-white">{item.title || item.headline}</p>
                  <p className="text-xs text-gray-500 dark:text-gray-400 mt-1 line-clamp-2">
                    {item.description || item.summary || 'Read the full article for more details.'}
                  </p>
                </a>
              ))}
              {!newsLoading && !newsError && liveNews.length === 0 && (
                <div className="text-xs text-gray-500">No live news available.</div>
              )}
            </div>
          </div>

          <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
            <div className="flex items-center justify-between mb-3">
              <h3 className="text-sm font-semibold text-gray-900 dark:text-white">Watchlist</h3>
              <span className="text-[11px] uppercase tracking-wide text-gray-400">{watchlist.length}/12</span>
            </div>
            <div className="space-y-3">
              {watchlistItems.map((item) => {
                const history = item.bundle?.history?.length ? item.bundle.history : item.bundle?.alphaHistory || [];
                const miniHistory = sliceHistory(history, 30);
                const price = item.bundle?.finnhubQuote?.c ?? item.bundle?.alphaQuote?.price;
                const change = item.bundle?.finnhubQuote?.dp ?? item.bundle?.alphaQuote?.changePercent;
                const min = miniHistory.length > 0 ? Math.min(...miniHistory.map((p) => p.close || 0)) : 0;
                const max = miniHistory.length > 0 ? Math.max(...miniHistory.map((p) => p.close || 0)) : 0;
                const range = max - min || 1;
                return (
                  <div key={item.symbol} className="border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
                    <div className="flex items-center justify-between">
                      <button
                        onClick={() => setSelectedSymbol(item.symbol)}
                        className="text-left"
                      >
                        <div className="text-sm font-semibold text-gray-900 dark:text-white">
                          {item.company?.name || item.symbol}
                        </div>
                        <div className="text-xs text-gray-500 dark:text-gray-400">{item.symbol}</div>
                      </button>
                      <div className="text-right">
                        <div className="text-sm font-semibold text-gray-900 dark:text-white">
                          {formatCurrency(price)}
                        </div>
                        <div className={`text-xs ${
                          change === undefined
                            ? 'text-gray-400'
                            : change >= 0
                              ? 'text-emerald-600'
                              : 'text-red-500'
                        }`}>
                          {change === undefined ? '—' : `${change >= 0 ? '+' : ''}${formatNumber(change)}%`}
                        </div>
                      </div>
                    </div>
                    {miniHistory.length > 0 ? (
                      <svg className="w-full h-12 mt-2" viewBox="0 0 160 48" preserveAspectRatio="none">
                        <polyline
                          fill="none"
                          stroke={change !== undefined && change < 0 ? '#ef4444' : '#10b981'}
                          strokeWidth="2"
                          points={miniHistory
                            .map((point, i) => {
                              const x = (i / (miniHistory.length - 1)) * 160;
                              const y = 48 - ((point.close - min) / range) * 44;
                              return `${x},${y}`;
                            })
                            .join(' ')}
                        />
                      </svg>
                    ) : (
                      <div className="text-[11px] text-gray-500 mt-2">No history yet.</div>
                    )}
                    <div className="flex items-center justify-between mt-2">
                      <div className="text-[11px] text-gray-500">
                        30D range
                      </div>
                      <button
                        onClick={() => handleWatchlistToggle(item.symbol)}
                        className="text-[11px] text-red-500 font-semibold"
                      >
                        Remove
                      </button>
                    </div>
                  </div>
                );
              })}
              {watchlistItems.length === 0 && (
                <div className="text-xs text-gray-500">Add companies to track performance trends.</div>
              )}
            </div>
          </div>
        </div>
      </div>
      {showBuyConfirm && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50" onClick={() => setShowBuyConfirm(false)}>
          <div
            className="bg-white dark:bg-gray-800 rounded-xl p-5 w-[360px] border border-gray-200 dark:border-gray-700"
            onClick={(event) => event.stopPropagation()}
          >
            <h3 className="text-lg font-semibold text-gray-900 dark:text-white">Confirm purchase</h3>
            <p className="text-sm text-gray-500 dark:text-gray-400 mt-1">
              Add {selectedSymbol.toUpperCase()} to your holdings?
            </p>
            <div className="mt-4 space-y-2 text-sm">
              <div className="flex items-center justify-between">
                <span className="text-gray-500 dark:text-gray-400">Quantity</span>
                <span className="font-semibold text-gray-900 dark:text-white">{buyQuantity}</span>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-gray-500 dark:text-gray-400">Est. price</span>
                <span className="font-semibold text-gray-900 dark:text-white">
                  {displayPrice ? formatCurrency(displayPrice) : '—'}
                </span>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-gray-500 dark:text-gray-400">Est. total</span>
                <span className="font-semibold text-gray-900 dark:text-white">
                  {displayPrice && buyQuantity ? formatCurrency(displayPrice * Number(buyQuantity)) : '—'}
                </span>
              </div>
            </div>
            {buyError && (
              <p className="text-[11px] text-red-500 mt-3">{buyError}</p>
            )}
            <div className="flex gap-2 mt-5">
              <button
                onClick={() => setShowBuyConfirm(false)}
                className="flex-1 px-3 py-2 text-sm border border-gray-300 dark:border-gray-600 rounded hover:bg-gray-50 dark:hover:bg-gray-700 transition-colors"
                disabled={buyLoading}
              >
                Cancel
              </button>
              <button
                onClick={handleBuyConfirm}
                className="flex-1 px-3 py-2 text-sm bg-red-600 text-white rounded hover:bg-red-700 transition-colors disabled:opacity-50"
                disabled={buyLoading}
              >
                {buyLoading ? 'Buying...' : 'Confirm Buy'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
