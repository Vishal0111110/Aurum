import { ReactNode, useEffect, useState } from 'react';
import { useAppStore } from '@/store/appStore';
import { apiClient } from '@/api/client';
import TopBar from './TopBar';
import Sidebar from './Sidebar';
import TerminalMode from '@/components/terminal/TerminalMode';
import { AUTO_REFRESH_INTERVAL } from '@/utils/constants';

interface LayoutProps {
  children: ReactNode;
}

export default function Layout({ children }: LayoutProps) {
  const {
    isTerminalMode,
    setPortfolio,
    setAlerts,
    setUnreadNewsCount,
    setRecentNews,
  } = useAppStore();

  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  useEffect(() => {
    const fetchData = async () => {
      try {
        console.log('Fetching portfolio data...');
        const portfolioData = await apiClient.getPortfolio();
        console.log('Portfolio data received:', portfolioData);
        
        // Fetch positions separately
        let positions = [];
        try {
          const positionsResponse = await apiClient.getPositions();
          console.log('Positions response:', positionsResponse);
          positions = positionsResponse.value || positionsResponse || [];
          
          // Transform positions to match frontend format
          positions = positions.map((pos: any) => ({
            id: pos.positionId,
            symbol: pos.ticker,
            quantity: pos.quantity,
            entryPrice: pos.avgCost,
            currentPrice: pos.currentPrice,
            costBasis: pos.totalCost,
            unrealizedPnL: pos.unrealizedPnL,
            unrealizedPnLPercent: pos.returnPercentage,
            riskScore: 50,
            assetType: pos.assetType,
            exchange: pos.exchange || 'N/A'
          }));
          console.log('Transformed positions:', positions);
        } catch (err) {
          console.warn('Failed to fetch positions:', err);
        }
        
        // Transform backend DTO to frontend format
        const transformedPortfolio = {
          totalValue: Number(portfolioData.totalMarketValue) || 0,
          cash: 10000,
          buyingPower: 50000,
          marginUsed: 20,
          maintenanceMargin: 5000,
          todayPnL: Number(portfolioData.unrealizedPnL) || 0,
          todayPnLPercent: Number(portfolioData.returnPercentage) || 0,
          riskScore: 50,
          positions: positions
        };
        
        console.log('Transformed portfolio:', transformedPortfolio);
        setPortfolio(transformedPortfolio);

        try {
          const alertsData = await apiClient.getAgentAlerts();
          setAlerts(alertsData);
        } catch (err) {
          console.warn('Failed to fetch alerts:', err);
          setAlerts([]);
        }

        try {
          const newsData = await apiClient.getLatestNews();
          if (newsData && newsData.length > 0) {
            setRecentNews(newsData);
            setUnreadNewsCount(Math.min(newsData.length, 3));
          } else {
            // Mock news if none available
            const mockNews = [
              {
                id: 1,
                headline: 'Market Update: Tech Stocks Rally',
                summary: 'Technology sector shows strong gains amid positive earnings reports',
                source: 'Market Watch',
                url: null,
                publishedAt: new Date().toISOString(),
                symbols: ['AAPL', 'TSLA'],
                sentiment: 'Bullish' as const,
                relevanceScore: 0.9
              },
              {
                id: 2,
                headline: 'Fed Signals Interest Rate Stability',
                summary: 'Federal Reserve indicates rates will remain steady through Q2',
                source: 'Reuters',
                url: null,
                publishedAt: new Date(Date.now() - 3600000).toISOString(),
                symbols: [],
                sentiment: 'Neutral' as const,
                relevanceScore: 0.8
              }
            ];
            setRecentNews(mockNews);
            setUnreadNewsCount(2);
          }
        } catch (err) {
          console.warn('Failed to fetch news:', err);
          setRecentNews([]);
          setUnreadNewsCount(0);
        }

        setLoadError(null);
        setIsLoading(false);
      } catch (error: any) {
        console.error('Failed to fetch portfolio data:', error);
        setLoadError(error?.message || 'Failed to load portfolio data');
        setIsLoading(false);
      }
    };

    fetchData();
    const interval = setInterval(fetchData, AUTO_REFRESH_INTERVAL);
    return () => clearInterval(interval);
  }, [setPortfolio, setAlerts, setUnreadNewsCount, setRecentNews]);

  useEffect(() => {
    const handleKeyboard = (e: KeyboardEvent) => {
      if (e.ctrlKey && e.key === '`') {
        e.preventDefault();
        useAppStore.getState().toggleTerminalMode();
      }
    };

    window.addEventListener('keydown', handleKeyboard);
    return () => window.removeEventListener('keydown', handleKeyboard);
  }, [isTerminalMode]);

  if (isTerminalMode) {
    return (
      <div className="h-screen flex flex-col">
        <TopBar />
        <TerminalMode />
      </div>
    );
  }

  if (isLoading) {
    return (
      <div className="h-screen flex flex-col bg-gray-50 dark:bg-gray-900">
        <div className="h-16 bg-white dark:bg-gray-800 border-b border-gray-200 dark:border-gray-700 flex items-center px-6">
          <div className="text-2xl font-bold text-red-700">AURUM</div>
        </div>
        <div className="flex-1 flex items-center justify-center">
          <div className="text-center">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-red-700 mx-auto mb-4"></div>
            <div className="text-xl font-semibold mb-2 text-gray-900 dark:text-gray-100">Loading...</div>
            <div className="text-gray-500 dark:text-gray-400">Fetching portfolio data</div>
          </div>
        </div>
      </div>
    );
  }

  if (loadError) {
    return (
      <div className="h-screen flex flex-col bg-gray-50 dark:bg-gray-900">
        <div className="h-16 bg-white dark:bg-gray-800 border-b border-gray-200 dark:border-gray-700 flex items-center px-6">
          <div className="text-2xl font-bold text-red-700">AURUM</div>
        </div>
        <div className="flex-1 flex items-center justify-center">
          <div className="text-center">
            <div className="text-xl font-semibold text-red-500 mb-2">Error</div>
            <div className="text-gray-500 dark:text-gray-400 mb-4">{loadError}</div>
            <button
              onClick={() => window.location.reload()}
              className="px-4 py-2 bg-red-700 text-white rounded-md hover:bg-red-800"
            >
              Reload
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="h-screen flex flex-col">
      <TopBar />
      <div className="flex-1 flex overflow-hidden">
        <Sidebar />
        <main className="flex-1 overflow-auto custom-scrollbar bg-gray-50/80 dark:bg-gray-900">
          {children}
        </main>
      </div>
    </div>
  );
}
