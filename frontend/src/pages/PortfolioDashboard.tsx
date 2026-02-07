import { useState, useEffect } from 'react';
import { useAppStore } from '@/store/appStore';
import { apiClient } from '@/api/client';
import { Position } from '@/types';
import { Plus, RefreshCw } from 'lucide-react';
import { formatPercent, getPnLColorClass } from '@/utils/helpers';
import { TIME_RANGES } from '@/utils/constants';
import PositionList from '@/components/portfolio/PositionList';
import AllocationChart from '@/components/portfolio/AllocationChart';
import RiskDecompositionChart from '@/components/portfolio/RiskDecompositionChart';
import IntelligencePanel from '@/components/portfolio/IntelligencePanel';
import AgentDebatePanel from '@/components/portfolio/AgentDebatePanel';
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';

export default function PortfolioDashboard() {
  const { portfolio, loading } = useAppStore();
  const [positions, setPositions] = useState<Position[]>([]);
  const [timeRange, setTimeRange] = useState('week');
  const [filterType, setFilterType] = useState('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [showAddPosition, setShowAddPosition] = useState(false);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [performanceHistory, setPerformanceHistory] = useState<any>(null);
  const [riskData, setRiskData] = useState<any>(null);
  const [selectedPosition, setSelectedPosition] = useState<string | null>(null);
  const [positionPerformance, setPositionPerformance] = useState<any>(null);
  const [liveNews, setLiveNews] = useState<any[]>([]);
  const [loadingNews, setLoadingNews] = useState(false);
  const [newPosition, setNewPosition] = useState({
    ticker: '',
    quantity: '',
    assetType: 'STOCK'
  });
  const [activePanel, setActivePanel] = useState<'intelligence' | 'debates'>('debates');
  const [expandedIntelligence, setExpandedIntelligence] = useState(true);
  const [expandedNews, setExpandedNews] = useState(true);
  const [rightPanelWidth, setRightPanelWidth] = useState(320);

  useEffect(() => {
    if (portfolio && portfolio.positions && portfolio.positions.length > 0) {
      setPositions(portfolio.positions);
      // Fetch news after positions are set
      fetchLiveNewsForPortfolio(portfolio.positions);
    }
    loadIntelligenceData();
    fetchRiskData();
  }, [portfolio]);

  const handleResizeStart = (event: React.MouseEvent<HTMLDivElement>) => {
    event.preventDefault();
    const startX = event.clientX;
    const startWidth = rightPanelWidth;
    const minWidth = 280;
    const maxWidth = 460;

    const onMouseMove = (moveEvent: MouseEvent) => {
      const nextWidth = Math.min(
        maxWidth,
        Math.max(minWidth, startWidth + (startX - moveEvent.clientX))
      );
      setRightPanelWidth(nextWidth);
    };

    const onMouseUp = () => {
      window.removeEventListener('mousemove', onMouseMove);
      window.removeEventListener('mouseup', onMouseUp);
    };

    window.addEventListener('mousemove', onMouseMove);
    window.addEventListener('mouseup', onMouseUp);
  };

  useEffect(() => {
    // Fetch performance data when time range changes
    fetchPerformanceData();
  }, [timeRange]);

  const fetchLiveNewsForPortfolio = async (positionsToFetch: Position[]) => {
    try {
      if (positionsToFetch && positionsToFetch.length > 0) {
        setLoadingNews(true);
        console.log('=== FETCHING LIVE NEWS ===');
        const symbols = positionsToFetch.map(p => p.symbol);
        console.log('Symbols:', symbols);
        
        const news = await apiClient.getLiveNews(symbols, 10);
        console.log('Raw API Response:', news);
        console.log('News is array?', Array.isArray(news));
        console.log('News length:', news?.length);
        console.log('News data:', JSON.stringify(news, null, 2));
        
        if (Array.isArray(news) && news.length > 0) {
          console.log('First news item keys:', Object.keys(news[0]));
          console.log('First news item:', JSON.stringify(news[0], null, 2));
          console.log('Setting news state with', news.length, 'items');
          setLiveNews(news);
        } else {
          console.log('News is empty or not array, setting empty array');
          setLiveNews([]);
        }
      }
    } catch (error) {
      console.error('Failed to fetch live news:', error);
      setLiveNews([]);
    } finally {
      setLoadingNews(false);
    }
  };

  const fetchPerformanceData = async () => {
    try {
      const perfHistory = await apiClient.getPerformanceHistory(timeRange);
      setPerformanceHistory(perfHistory);
    } catch (error) {
      console.error('Failed to fetch performance history:', error);
    }
  };

  const fetchRiskData = async () => {
    try {
      const risk = await apiClient.getRiskDecomposition();
      setRiskData(risk);
    } catch (error) {
      console.error('Failed to fetch risk data:', error);
    }
  };

  const loadIntelligenceData = async () => {
    try {
      // First, refresh alerts with latest AI insights from Gemini 2.0 Flash
      await apiClient.refreshAgentAlerts();
      
      // Load refreshed alerts
      const alertsData = await apiClient.getAgentAlerts();
      useAppStore.getState().setAlerts(alertsData || []);
      
      // Load recent news
      const newsData = await apiClient.getRecentNews(24);
      useAppStore.getState().setRecentNews(newsData || []);
    } catch (error) {
      console.error('Failed to load intelligence data:', error);
    }
  };

  const handleRefresh = async () => {
    try {
      setIsRefreshing(true);
      const portfolioData = await apiClient.getPortfolio();
      const positionsResponse = await apiClient.getPositions();
      // Performance data available for future use
      // const performanceData = await apiClient.getPerformance();
      const positionsData = positionsResponse.value || positionsResponse || [];
      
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
        positions: positions
      };
      
      useAppStore.getState().setPortfolio(transformedPortfolio);

      // Fetch agent alerts
      try {
        const alerts = await apiClient.getAgentAlerts();
        useAppStore.getState().setAlerts(alerts);
      } catch (error) {
        console.error('Failed to fetch agent alerts:', error);
      }
    } catch (error) {
      console.error('Failed to refresh portfolio:', error);
    } finally {
      setIsRefreshing(false);
    }
  };

  useEffect(() => {
    // Auto-refresh prices and PnL every 20 seconds
    const refreshInterval = setInterval(async () => {
      console.log('Auto-refreshing prices and PnL...');
      try {
        await handleRefresh();
        await fetchPerformanceData();
        await fetchRiskData();
      } catch (error) {
        console.error('Auto-refresh failed:', error);
      }
    }, 20000); // 20 seconds

    return () => clearInterval(refreshInterval);
  }, [timeRange]); // Include timeRange to refresh history when it changes

  const handleAddPosition = async () => {
    try {
      if (!newPosition.ticker || !newPosition.quantity) {
        alert('Please fill in all fields');
        return;
      }
      
      // Fetch current price from Yahoo Finance (works for new tickers)
      let currentPrice = 0;
      try {
        const priceData = await apiClient.refreshPriceFromYahoo(newPosition.ticker.toUpperCase());
        currentPrice = priceData.price || 0;
      } catch (error) {
        console.error('Failed to fetch price:', error);
        alert('Could not fetch current price for ' + newPosition.ticker + '. Please check the ticker symbol.');
        return;
      }
      
      if (!currentPrice || currentPrice <= 0) {
        alert('Invalid price received for ' + newPosition.ticker);
        return;
      }

      const confirmAdd = window.confirm(
        `Add ${newPosition.quantity} ${newPosition.ticker.toUpperCase()} at approx ${currentPrice.toFixed(2)} per share?`
      );
      if (!confirmAdd) {
        return;
      }
      
      await apiClient.addPosition({
        ticker: newPosition.ticker.toUpperCase(),
        quantity: parseFloat(newPosition.quantity),
        price: currentPrice,
        assetType: newPosition.assetType,
        exchange: 'NASDAQ'
      });

      apiClient.createDecision({
        symbol: newPosition.ticker.toUpperCase(),
        action: 'BUY',
        intent: 'New position from Holdings',
        outcome: 'PENDING',
        riskScore: 50
      }).catch(() => undefined);
      
      setShowAddPosition(false);
      setNewPosition({ ticker: '', quantity: '', assetType: 'STOCK' });
      await handleRefresh();
    } catch (error: any) {
      console.error('Failed to add position:', error);
      alert('Failed to add position: ' + (error?.response?.data?.message || error.message));
    }
  };

  const handleViewPositionPerformance = async (ticker: string) => {
    try {
      setSelectedPosition(ticker);
      const perfData = await apiClient.getPositionPerformance(ticker);
      setPositionPerformance(perfData);
    } catch (error) {
      console.error('Failed to fetch position performance:', error);
      alert('Failed to load position performance');
    }
  };

  const filteredPositions = positions.filter((pos) => {
    // Filter by type
    if (filterType !== 'all') {
      const assetType = pos.assetType?.toUpperCase() || 'STOCK';
      
      switch (filterType) {
        case 'long':
          // Long positions are stocks and ETFs
          if (assetType !== 'STOCK' && assetType !== 'ETF') return false;
          break;
        case 'short':
          // Short positions would have negative quantity (not implemented yet)
          if (pos.quantity >= 0) return false;
          break;
        case 'options':
          if (assetType !== 'OPTION') return false;
          break;
        case 'cash':
          if (assetType !== 'CASH') return false;
          break;
        default:
          break;
      }
    }
    
    // Filter by search
    if (searchQuery) {
      return pos.symbol.toLowerCase().includes(searchQuery.toLowerCase());
    }
    
    return true;
  });

  if (loading) {
    return (
      <div className="flex items-center justify-center h-full">
        <div className="text-gray-500">Loading portfolio...</div>
      </div>
    );
  }

  return (
    <div className="h-full flex flex-col">
      {/* Top Action Bar */}
      <div className="bg-white/90 dark:bg-gray-800/80 border-b border-gray-200/70 dark:border-gray-700/70 px-6 py-3">
        <div className="flex items-center justify-between">
          <div className="flex flex-wrap items-center gap-4">
            <div>
              <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white">Holdings</h1>
              <p className="text-sm text-gray-500 dark:text-gray-400">Assets, returns, and positions at a glance</p>
            </div>
            <div className="h-8 w-px bg-gray-200 dark:bg-gray-700 hidden md:block" />
            <button 
              onClick={() => setShowAddPosition(true)}
              className="px-4 py-2 rounded-lg text-xs font-semibold uppercase tracking-wide border transition-colors bg-red-600 text-white border-red-600 hover:bg-red-700 flex items-center gap-1.5"
            >
              <Plus size={16} />
              <span>New Position</span>
            </button>
            
            <select
              value={timeRange}
              onChange={(e) => setTimeRange(e.target.value)}
              className="px-3 py-2 text-sm border border-gray-200/80 dark:border-gray-700/80 rounded-lg bg-white/90 dark:bg-gray-900/40 text-gray-700 dark:text-gray-200 focus:outline-none focus:ring-2 focus:ring-red-500/20"
            >
              {TIME_RANGES.map((range) => (
                <option key={range.value} value={range.value}>
                  {range.label}
                </option>
              ))}
            </select>
          </div>

          <button
            onClick={handleRefresh}
            disabled={isRefreshing}
            className="px-4 py-2 text-xs font-semibold uppercase tracking-wide border border-gray-200/70 dark:border-gray-700/70 rounded-lg bg-white/80 dark:bg-gray-900/40 text-gray-700 dark:text-gray-200 hover:border-red-500/40 transition-colors flex items-center gap-1.5 disabled:opacity-50"
          >
            <RefreshCw size={16} className={isRefreshing ? 'animate-spin' : ''} />
            <span>{isRefreshing ? 'Refreshing...' : 'Refresh'}</span>
          </button>
          <div className="text-xs text-gray-500 ml-3">
            Auto-refresh: 20s
          </div>
        </div>
      </div>

      {/* Main Content - 3 Column Layout */}
      <div className="flex-1 flex items-stretch overflow-hidden gap-4 p-4">
        {/* Left Column - Position List (40%) */}
        <div className="w-2/5 min-w-[320px] flex flex-col bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg overflow-hidden">
          <div className="border-b border-gray-200/70 dark:border-gray-700/70 p-4 bg-white/90 dark:bg-gray-800/80">
            <div className="flex items-center justify-between mb-3">
              <h4 className="text-sm font-semibold text-gray-900 dark:text-gray-100">Holdings Performance</h4>
              <span className="text-xs text-gray-500 dark:text-gray-400">Assets vs return</span>
            </div>
            {filteredPositions.length > 0 ? (
              <div className="space-y-3 max-h-48 overflow-auto custom-scrollbar pr-2">
                {filteredPositions.map((position) => {
                  const marketValue = (position.currentPrice || 0) * (position.quantity || 0);
                  const costBasis = position.costBasis || 0;
                  const values = [costBasis, marketValue];
                  const maxVal = Math.max(...values, 1);
                  const minVal = Math.min(...values, 0);
                  const range = maxVal - minVal || 1;
                  const points = values
                    .map((val, index) => {
                      const x = (index / (values.length - 1)) * 100;
                      const y = 40 - ((val - minVal) / range) * 32;
                      return `${x},${y}`;
                    })
                    .join(' ');
                  const returnPercent = position.unrealizedPnLPercent || 0;

                  return (
                    <div key={position.id} className="flex items-center justify-between gap-3">
                      <div>
                        <div className="text-xs font-semibold text-gray-900 dark:text-gray-100">{position.symbol}</div>
                        <div className="text-[10px] text-gray-500 dark:text-gray-400">${marketValue.toFixed(0)} vs ${costBasis.toFixed(0)}</div>
                      </div>
                      <div className="flex-1">
                        <svg viewBox="0 0 100 40" className="w-full h-8">
                          <polyline
                            fill="none"
                            stroke={returnPercent >= 0 ? '#10b981' : '#ef4444'}
                            strokeWidth="2"
                            points={points}
                          />
                        </svg>
                      </div>
                      <div className={`text-xs font-semibold ${getPnLColorClass(returnPercent)}`}>
                        {formatPercent(returnPercent)}
                      </div>
                    </div>
                  );
                })}
              </div>
            ) : (
              <div className="text-xs text-gray-500 dark:text-gray-400">No holdings to chart</div>
            )}
          </div>

          <div className="flex-1 min-h-0">
            <PositionList
              positions={filteredPositions}
              filterType={filterType}
              setFilterType={setFilterType}
              searchQuery={searchQuery}
              setSearchQuery={setSearchQuery}
              onRefresh={handleRefresh}
              onViewPerformance={handleViewPositionPerformance}
            />
          </div>
        </div>

        {/* Center Column - Visual Overview (35%) */}
        <div className="flex-1 min-w-0 flex flex-col bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg overflow-visible">
          <div className="border-b border-gray-200/70 dark:border-gray-700/70 p-4">
            <div className="flex items-center justify-between">
              <div>
                <h4 className="text-sm font-semibold text-gray-900 dark:text-gray-100">Portfolio Overview</h4>
                <p className="text-[11px] text-gray-500 dark:text-gray-400">Allocation, risk, and performance</p>
              </div>
              <span className="text-[11px] text-gray-400">
                {TIME_RANGES.find((range) => range.value === timeRange)?.label || timeRange}
              </span>
            </div>
          </div>
          <div className="flex-1 min-h-0 flex flex-col p-4 space-y-4 overflow-auto">
            <div className="flex-none">
              <AllocationChart positions={positions} />
            </div>
          
            {/* Risk Exposure */}
            <div className="flex-none bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-4">
              <h3 className="text-sm font-semibold text-gray-900 dark:text-gray-100 mb-3">Risk Exposure</h3>
              <RiskDecompositionChart riskData={riskData} loading={!riskData} compact={true} />
            </div>

            {/* Portfolio Timeline */}
            <div className="flex-none bg-white/90 dark:bg-gray-800/80 rounded-lg border border-gray-200/70 dark:border-gray-700/70 p-4">
              <h3 className="text-sm font-semibold text-gray-900 dark:text-gray-100 mb-3">Portfolio Timeline</h3>
              {performanceHistory && performanceHistory.dataPoints ? (
                <div className="space-y-3">
                  <div className="flex justify-between text-sm mb-4">
                    <div>
                      <span className="text-gray-500 dark:text-gray-400">Change: </span>
                      <span className={getPnLColorClass(performanceHistory.change || 0)}>
                        ${(performanceHistory.change || 0).toFixed(2)} 
                        ({(performanceHistory.changePercent || 0).toFixed(2)}%)
                      </span>
                    </div>
                    <div className="text-xs text-gray-500 dark:text-gray-400">
                      Period: {TIME_RANGES.find(r => r.value === timeRange)?.label || timeRange}
                    </div>
                  </div>
                  <div className="h-28 relative">
                    <svg className="w-full h-full" viewBox="0 0 400 100" preserveAspectRatio="none">
                      <polyline
                        fill="none"
                        stroke={performanceHistory.change >= 0 ? '#10b981' : '#ef4444'}
                        strokeWidth="2"
                        points={performanceHistory.dataPoints
                          .map((point: any, i: number) => {
                            const x = (i / (performanceHistory.dataPoints.length - 1)) * 400;
                            const maxVal = Math.max(...performanceHistory.dataPoints.map((p: any) => p.portfolioValue || 0));
                            const minVal = Math.min(...performanceHistory.dataPoints.map((p: any) => p.portfolioValue || 0));
                            const range = maxVal - minVal || 1;
                            const y = 100 - ((point.portfolioValue - minVal) / range) * 100;
                            return `${x},${y}`;
                          })
                          .join(' ')}
                      />
                    </svg>
                  </div>
                  <div className="flex justify-between text-xs text-gray-500 dark:text-gray-400">
                    <span>${(performanceHistory.startValue || 0).toFixed(0)}</span>
                    <span>${(performanceHistory.currentValue || 0).toFixed(0)}</span>
                  </div>
                </div>
              ) : (
                <div className="h-32 flex items-center justify-center text-gray-500">
                  Loading timeline...
                </div>
              )}
            </div>
          </div>
        </div>

        <div
          onMouseDown={handleResizeStart}
          className="w-1 flex-none cursor-col-resize bg-transparent hover:bg-gray-200/70 dark:hover:bg-gray-800/60 transition-colors"
          aria-label="Resize right panel"
          title="Drag to resize"
        />

        {/* Right Column - AI Insights */}
        <div
          className="flex-none min-w-[280px] flex flex-col overflow-hidden bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg"
          style={{ width: rightPanelWidth }}
        >
          <div className="border-b border-gray-200/70 dark:border-gray-700/70 p-3">
            <div className="flex items-center justify-between">
              <div>
                <h4 className="text-sm font-semibold text-gray-900 dark:text-gray-100">AI Insights</h4>
                <p className="text-[11px] text-gray-500 dark:text-gray-400">Alerts, debates, and news</p>
              </div>
            </div>
          </div>
          <div className="flex-1 min-h-0 flex flex-col p-3 gap-3">
            <div className="grid grid-cols-2 gap-2">
              {[
                { name: 'Risk', tone: 'Watch exposure & VaR', status: 'Elevated', color: 'text-red-500', badge: 'bg-red-50 border-red-200 text-red-600' },
                { name: 'Alpha', tone: 'Momentum tilt intact', status: 'Constructive', color: 'text-emerald-500', badge: 'bg-emerald-50 border-emerald-200 text-emerald-600' },
                { name: 'Behavioral', tone: 'Avoid overtrading', status: 'Neutral', color: 'text-gray-500', badge: 'bg-gray-50 border-gray-200 text-gray-600' },
                { name: 'Devils', tone: 'Stress test downside', status: 'Caution', color: 'text-amber-500', badge: 'bg-amber-50 border-amber-200 text-amber-600' }
              ].map((agent) => (
                <div
                  key={agent.name}
                  className="rounded-lg border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40 p-2.5"
                >
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-semibold text-gray-900 dark:text-gray-100">{agent.name}</span>
                    <span className={`text-[10px] font-semibold uppercase tracking-wide px-2 py-0.5 rounded-full border ${agent.badge} dark:bg-transparent dark:border-gray-700/60 dark:text-gray-300`}>
                      {agent.status}
                    </span>
                  </div>
                  <div className="mt-1 text-[11px] text-gray-500 dark:text-gray-400 line-clamp-2">
                    {agent.tone}
                  </div>
                </div>
              ))}
            </div>
          {/* Live Intelligence Expandable Section - Dynamic height */}
          <div className={`flex flex-col overflow-hidden rounded-lg border border-gray-200/70 dark:border-gray-700/70 bg-white/90 dark:bg-gray-900/50 ${expandedIntelligence ? 'flex-1' : ''}`}>
            {/* Header - Always Visible */}
            <button
              onClick={() => setExpandedIntelligence(!expandedIntelligence)}
              className="px-3 py-2.5 border-b border-gray-200/70 dark:border-gray-700/70 hover:bg-gray-50/70 dark:hover:bg-gray-900/60 transition-colors flex-shrink-0"
            >
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <div className="w-2 h-2 bg-red-500 rounded-full"></div>
                  <h3 className="text-xs font-semibold text-gray-700 dark:text-gray-200 uppercase tracking-wider">Live Intelligence</h3>
                </div>
                <svg
                  className={`w-4 h-4 text-gray-500 dark:text-gray-400 transition-transform ${expandedIntelligence ? '' : '-rotate-90'}`}
                  fill="none"
                  stroke="currentColor"
                  viewBox="0 0 24 24"
                >
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 14l-7 7m0 0l-7-7m7 7V3" />
                </svg>
              </div>
            </button>

            {/* Expandable Content */}
            {expandedIntelligence && (
              <div className="flex-1 min-h-0 overflow-hidden flex flex-col">
                {/* Panel Toggle */}
                <div className="p-3 border-b border-gray-200/70 dark:border-gray-700/70 bg-white/70 dark:bg-gray-900/30 flex-shrink-0">
                  <div className="flex gap-1 mb-3">
                    <button
                      onClick={() => setActivePanel('intelligence')}
                      className={`flex-1 px-3 py-2 text-xs font-semibold uppercase tracking-wide rounded-lg transition-colors border ${
                        activePanel === 'intelligence'
                          ? 'bg-red-600 text-white border-red-600'
                          : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
                      }`}
                    >
                      Alerts
                    </button>
                    <button
                      onClick={() => setActivePanel('debates')}
                      className={`flex-1 px-3 py-2 text-xs font-semibold uppercase tracking-wide rounded-lg transition-colors border ${
                        activePanel === 'debates'
                          ? 'bg-red-600 text-white border-red-600'
                          : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/60'
                      }`}
                    >
                      Debates
                    </button>
                  </div>
                  {/* Quick Stats */}
                  <div className="space-y-2 pt-2 border-t border-gray-200/70 dark:border-gray-700/70">
                    {(portfolio?.positions?.length || 0) > 0 ? (
                      portfolio?.positions?.slice(0, 1).map((pos, idx) => (
                        <div key={idx} className="text-xs p-2 rounded border border-gray-200/70 dark:border-gray-700/70 bg-white/80 dark:bg-gray-900/40">
                          <div className="font-medium text-gray-900 dark:text-gray-100">{pos.symbol}</div>
                          <div className={`text-xs mt-0.5 ${pos.unrealizedPnLPercent >= 0 ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-500 dark:text-red-400'}`}>
                            {pos.unrealizedPnLPercent >= 0 ? '+' : ''}{pos.unrealizedPnLPercent.toFixed(2)}% • {pos.quantity}x
                          </div>
                        </div>
                      ))
                    ) : (
                      <div className="text-xs text-gray-500 dark:text-gray-400 p-2">No positions tracked</div>
                    )}
                  </div>
                </div>

                {/* Main Panel Content - Flexible */}
                <div className="flex-1 min-h-0 overflow-hidden flex flex-col">
                  {activePanel === 'intelligence' ? (
                    <IntelligencePanel />
                  ) : (
                    <AgentDebatePanel />
                  )}
                </div>
              </div>
            )}
          </div>

          {/* Live Market News Section - Dynamic height (fills space when Intelligence collapsed) */}
          <div className={`flex flex-col overflow-hidden rounded-lg border border-gray-200/70 dark:border-gray-700/60 bg-white/80 dark:bg-gray-900/50 ${expandedNews ? (expandedIntelligence ? 'h-56' : 'flex-1') : 'h-12'}`}>
            {/* Header - Always Visible */}
            <button
              onClick={() => setExpandedNews(!expandedNews)}
              className="px-3 py-2.5 border-b border-gray-200/70 dark:border-gray-700/60 hover:bg-gray-50/70 dark:hover:bg-gray-900/60 transition-colors flex-shrink-0"
            >
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <div className="w-1.5 h-1.5 bg-gray-400 rounded-full"></div>
                  <h3 className="text-xs font-semibold text-gray-700 dark:text-gray-200 uppercase">Market News</h3>
                </div>
                <svg
                  className={`w-3.5 h-3.5 text-gray-500 dark:text-gray-400 transition-transform ${expandedNews ? '' : '-rotate-90'}`}
                  fill="none"
                  stroke="currentColor"
                  viewBox="0 0 24 24"
                >
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 14l-7 7m0 0l-7-7m7 7V3" />
                </svg>
              </div>
            </button>

            {/* Expandable News Content */}
            {expandedNews && (
              <div className="flex-1 min-h-0 overflow-y-auto custom-scrollbar">
                {loadingNews ? (
                  <div className="text-xs text-gray-500 dark:text-gray-400 p-3 text-center animate-pulse">
                    Loading...
                  </div>
                ) : liveNews && Array.isArray(liveNews) && liveNews.length > 0 ? (
                  <div className="divide-y divide-gray-200/70 dark:divide-gray-700/60">
                    {liveNews.slice(0, 3).map((news: any, idx: number) => {
                      // Debug: log each news object
                      console.log(`News item ${idx}:`, news);
                      const title = news.headline || news.title || news.newsTitle || news.heading || news.article || news.text || 'Market update';
                      return (
                        <div key={idx} className="p-2.5 hover:bg-gray-50/70 dark:hover:bg-gray-800/40 transition-colors cursor-pointer text-xs" onClick={() => news.url && window.open(news.url, '_blank')}>
                          <div className="font-medium text-gray-900 dark:text-gray-100 truncate mb-0.5 overflow-hidden text-ellipsis" title={title}>
                            {title}
                          </div>
                          <div className="text-gray-600 dark:text-gray-400 text-xs line-clamp-1">
                            {news.source || news.sourceName || 'Market News'}
                          </div>
                        </div>
                      );
                    })}
                  </div>
                ) : (
                  <div className="text-xs text-gray-500 dark:text-gray-400 p-3 text-center">
                    {positions.length > 0 ? 'No news' : 'Add positions to see news'}
                  </div>
                )}
              </div>
            )}
          </div>
          </div>
        </div>
      </div>

      {/* Bottom Status Bar */}
      {portfolio && (
        <div className="bg-white/90 dark:bg-gray-800/80 border-t border-gray-200/70 dark:border-gray-700/70 px-6 py-3">
          <div className="flex items-center justify-between text-sm">
            <div className="flex items-center gap-6">
              <div>
                <span className="text-gray-500 dark:text-gray-400">Total Value:</span>{' '}
                <span className="font-semibold">${portfolio.totalValue.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</span>
              </div>
              <div>
                <span className="text-gray-500 dark:text-gray-400">Unrealized P&L:</span>{' '}
                <span className={`font-semibold ${getPnLColorClass(portfolio.todayPnL)}`}>
                  ${portfolio.todayPnL.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })} ({portfolio.todayPnLPercent.toFixed(2)}%)
                </span>
              </div>
              <div>
                <span className="text-gray-500 dark:text-gray-400">Positions:</span>{' '}
                <span className="font-semibold">{portfolio.positions.length}</span>
              </div>
            </div>
            <span className="text-gray-500 dark:text-gray-400 text-xs">
              {new Date().toLocaleTimeString()}
            </span>
          </div>
        </div>
      )}

      {/* Add Position Modal */}
      {showAddPosition && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
          <div className="bg-white dark:bg-gray-800 rounded p-6 w-96 border border-gray-200 dark:border-gray-700">
            <h2 className="text-lg font-semibold mb-4">Add New Position</h2>
            <div className="space-y-3">
              <div>
                <label className="block text-sm mb-1 text-gray-600 dark:text-gray-400">Ticker</label>
                <input
                  type="text"
                  value={newPosition.ticker}
                  onChange={(e) => setNewPosition({ ...newPosition, ticker: e.target.value.toUpperCase() })}
                  placeholder="AAPL"
                  className="w-full px-3 py-2 text-sm border border-gray-300/80 dark:border-gray-600/60 rounded focus:outline-none focus:ring-2 focus:ring-gray-900/10 dark:bg-gray-900/40"
                />
              </div>
              <div>
                <label className="block text-sm mb-1 text-gray-600 dark:text-gray-400">Quantity</label>
                <input
                  type="number"
                  value={newPosition.quantity}
                  onChange={(e) => setNewPosition({ ...newPosition, quantity: e.target.value })}
                  placeholder="100"
                  className="w-full px-3 py-2 text-sm border border-gray-300/80 dark:border-gray-600/60 rounded focus:outline-none focus:ring-2 focus:ring-gray-900/10 dark:bg-gray-900/40"
                />
              </div>
              <div>
                <label className="block text-sm mb-1 text-gray-600 dark:text-gray-400">Asset Type</label>
                <select
                  value={newPosition.assetType}
                  onChange={(e) => setNewPosition({ ...newPosition, assetType: e.target.value })}
                  className="w-full px-3 py-2 text-sm border border-gray-300/80 dark:border-gray-600/60 rounded focus:outline-none focus:ring-2 focus:ring-gray-900/10 dark:bg-gray-900/40"
                >
                  <option value="STOCK">Stock</option>
                  <option value="ETF">ETF</option>
                  <option value="BOND">Bond</option>
                </select>
              </div>
              <div className="text-xs text-gray-500 bg-gray-50 dark:bg-gray-700/50 p-2 rounded">
                Position will be added at current market price
              </div>
            </div>
            <div className="flex gap-2 mt-5">
              <button
                onClick={() => setShowAddPosition(false)}
                className="flex-1 px-4 py-2 text-sm font-medium border border-gray-300 dark:border-gray-600 rounded hover:bg-gray-50 dark:hover:bg-gray-700 transition-colors"
              >
                Cancel
              </button>
              <button
                onClick={handleAddPosition}
                className="flex-1 px-4 py-2 text-sm font-medium bg-gray-900 text-white rounded hover:bg-gray-800 transition-colors dark:bg-white dark:text-gray-900 dark:hover:bg-gray-100"
              >
                Add
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Position Performance Modal */}
      {selectedPosition && positionPerformance && (
        <div className="fixed inset-0 bg-black/60 backdrop-blur-sm flex items-center justify-center z-50 p-4">
          <div className="bg-white dark:bg-gray-900 rounded-2xl shadow-2xl max-w-5xl w-full max-h-[90vh] overflow-y-auto border border-gray-200 dark:border-gray-700">
            <div className="p-8">
              <div className="flex justify-between items-start mb-8">
                <div>
                  <h2 className="text-3xl font-bold text-gray-900 dark:text-white">
                    {selectedPosition}
                  </h2>
                  <p className="text-sm text-gray-500 dark:text-gray-400 mt-2">
                    Since {positionPerformance.purchaseDate ? new Date(positionPerformance.purchaseDate).toLocaleDateString() : 'N/A'}
                  </p>
                </div>
                <button
                  onClick={() => {
                    setSelectedPosition(null);
                    setPositionPerformance(null);
                  }}
                  className="text-gray-400 hover:text-gray-600 dark:hover:text-gray-200 transition-colors p-2 hover:bg-gray-100 dark:hover:bg-gray-800 rounded-lg"
                >
                  <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                  </svg>
                </button>
              </div>

              {/* Performance Summary */}
              <div className="grid grid-cols-4 gap-3 mb-8">
                <div className="bg-white/80 dark:bg-gray-900/40 p-4 rounded-lg border border-gray-200/70 dark:border-gray-700/60">
                  <p className="text-[11px] uppercase tracking-wide text-gray-500 dark:text-gray-400">Current Price</p>
                  <p className="text-2xl font-semibold text-gray-900 dark:text-white mt-1">
                    ${positionPerformance.currentPrice?.toFixed(2) || 'N/A'}
                  </p>
                </div>
                <div className="bg-white/80 dark:bg-gray-900/40 p-4 rounded-lg border border-gray-200/70 dark:border-gray-700/60">
                  <p className="text-[11px] uppercase tracking-wide text-gray-500 dark:text-gray-400">Market Value</p>
                  <p className="text-2xl font-semibold text-gray-900 dark:text-white mt-1">
                    ${positionPerformance.currentMarketValue?.toFixed(2) || 'N/A'}
                  </p>
                </div>
                <div className="bg-white/80 dark:bg-gray-900/40 p-4 rounded-lg border border-gray-200/70 dark:border-gray-700/60">
                  <p className="text-[11px] uppercase tracking-wide text-gray-500 dark:text-gray-400">Unrealized P/L</p>
                  <p className={`text-2xl font-semibold mt-1 ${(positionPerformance.unrealizedPnL || 0) >= 0 ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-500 dark:text-red-400'}`}>
                    ${positionPerformance.unrealizedPnL?.toFixed(2) || 'N/A'}
                  </p>
                </div>
                <div className="bg-white/80 dark:bg-gray-900/40 p-4 rounded-lg border border-gray-200/70 dark:border-gray-700/60">
                  <p className="text-[11px] uppercase tracking-wide text-gray-500 dark:text-gray-400">Return</p>
                  <p className={`text-2xl font-semibold mt-1 ${(positionPerformance.returnPercentage || 0) >= 0 ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-500 dark:text-red-400'}`}>
                    {positionPerformance.returnPercentage?.toFixed(2) || 'N/A'}%
                  </p>
                </div>
              </div>

              {/* Performance Chart */}
              <div className="bg-white/90 dark:bg-gray-800/80 p-6 rounded-lg border border-gray-200/70 dark:border-gray-700/70 mb-4">
                <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Price History</h3>
                {positionPerformance.dataPoints && positionPerformance.dataPoints.length > 0 ? (
                  <ResponsiveContainer width="100%" height={350}>
                    <LineChart data={positionPerformance.dataPoints} margin={{ top: 5, right: 30, left: 20, bottom: 5 }}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" opacity={0.4} />
                      <XAxis 
                        dataKey="timestamp" 
                        tickFormatter={(value: any) => new Date(value).toLocaleDateString()}
                        stroke="#9ca3af"
                        style={{ fontSize: '12px' }}
                      />
                      <YAxis 
                        stroke="#9ca3af"
                        style={{ fontSize: '12px' }}
                        domain={['dataMin - 0.5', 'dataMax + 0.5']}
                        tickFormatter={(value: number) => `$${value.toFixed(2)}`}
                      />
                      <Tooltip 
                        contentStyle={{
                          backgroundColor: 'rgba(255, 255, 255, 0.98)',
                          border: '1px solid rgba(229, 231, 235, 0.8)',
                          borderRadius: '10px',
                          color: '#111827',
                          boxShadow: '0 10px 15px -3px rgb(0 0 0 / 0.08)',
                          padding: '10px'
                        }}
                        labelFormatter={(value: any) => new Date(value).toLocaleString()}
                        formatter={(value: number) => [`$${value.toFixed(2)}`, 'Price']}
                      />
                      <Line 
                        type="monotone" 
                        dataKey="currentPrice" 
                        stroke="#ef4444" 
                        strokeWidth={2.5}
                        dot={false}
                        activeDot={{ r: 5, fill: '#ef4444', stroke: '#fff', strokeWidth: 2 }}
                      />
                    </LineChart>
                  </ResponsiveContainer>
                ) : (
                  <p className="text-center text-gray-400 dark:text-gray-500 py-12">
                    No performance data available yet. Data will be collected over time.
                  </p>
                )}
              </div>

              {/* P/L Chart */}
              <div className="bg-white/90 dark:bg-gray-800/80 p-6 rounded-lg border border-gray-200/70 dark:border-gray-700/70">
                <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Profit & Loss History</h3>
                {positionPerformance.dataPoints && positionPerformance.dataPoints.length > 0 ? (
                  <ResponsiveContainer width="100%" height={350}>
                    <LineChart data={positionPerformance.dataPoints} margin={{ top: 5, right: 30, left: 20, bottom: 5 }}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" opacity={0.4} />
                      <XAxis 
                        dataKey="timestamp" 
                        tickFormatter={(value: any) => new Date(value).toLocaleDateString()}
                        stroke="#9ca3af"
                        style={{ fontSize: '12px' }}
                      />
                      <YAxis 
                        stroke="#9ca3af"
                        style={{ fontSize: '12px' }}
                      />
                      <Tooltip 
                        contentStyle={{
                          backgroundColor: 'rgba(255, 255, 255, 0.98)',
                          border: '1px solid rgba(229, 231, 235, 0.8)',
                          borderRadius: '10px',
                          color: '#111827',
                          boxShadow: '0 10px 15px -3px rgb(0 0 0 / 0.08)',
                          padding: '10px'
                        }}
                        labelFormatter={(value: any) => new Date(value).toLocaleString()}
                        formatter={(value: number, name: string) => {
                          if (name === 'Unrealized P/L') return [`$${value.toFixed(2)}`, name];
                          if (name === 'Return %') return [`${value.toFixed(2)}%`, name];
                          return [value, name];
                        }}
                      />
                      <Legend wrapperStyle={{ paddingTop: '14px' }} />
                      <Line 
                        type="monotone" 
                        dataKey="unrealizedPnL" 
                        stroke="#9ca3af" 
                        name="Unrealized P/L"
                        strokeWidth={2}
                        dot={false}
                        activeDot={{ r: 4, fill: '#9ca3af', stroke: '#fff', strokeWidth: 2 }}
                      />
                      <Line 
                        type="monotone" 
                        dataKey="returnPercentage" 
                        stroke="#ef4444" 
                        name="Return %"
                        strokeWidth={2}
                        dot={false}
                        activeDot={{ r: 4, fill: '#ef4444', stroke: '#fff', strokeWidth: 2 }}
                      />
                    </LineChart>
                  </ResponsiveContainer>
                ) : (
                  <p className="text-center text-gray-400 dark:text-gray-500 py-12">
                    No P/L data available yet.
                  </p>
                )}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
