import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { ArrowLeft, TrendingUp, TrendingDown } from 'lucide-react';
import { apiClient } from '@/api/client';

export default function StockDetail() {
  const { symbol } = useParams<{ symbol: string }>();
  const navigate = useNavigate();
  const [stockData, setStockData] = useState<any>(null);
  const [historicalData, setHistoricalData] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (symbol) {
      loadStockData();
    }
  }, [symbol]);

  const loadStockData = async () => {
    try {
      setLoading(true);
      const [data, history] = await Promise.all([
        apiClient.getStockData(symbol!),
        apiClient.getHistoricalQuotes(symbol!)
      ]);
      setStockData(data);
      setHistoricalData(history || []);
    } catch (error) {
      console.error('Failed to load stock data:', error);
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-full">
        <div className="text-gray-500">Loading stock data...</div>
      </div>
    );
  }

  return (
    <div className="h-full flex flex-col p-5 gap-5 overflow-auto">
      {/* Header */}
      <div className="flex items-center gap-4">
        <button
          onClick={() => navigate('/')}
          className="p-2 hover:bg-gray-100/70 dark:hover:bg-gray-700/60 rounded-lg transition-colors"
        >
          <ArrowLeft size={20} />
        </button>
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white">{symbol}</h1>
          <p className="text-sm text-gray-500 dark:text-gray-400">Stock Performance</p>
        </div>
      </div>

      {/* Price Info */}
      {stockData && (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
            <div className="text-sm text-gray-500 mb-1">Current Price</div>
            <div className="text-2xl font-bold">${stockData.price?.c?.toFixed(2) || 'N/A'}</div>
          </div>
          <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
            <div className="text-sm text-gray-500 mb-1">Change</div>
            <div className={`text-2xl font-bold flex items-center gap-2 ${
              (stockData.price?.change || 0) >= 0 ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-500 dark:text-red-400'
            }`}>
              {(stockData.price?.change || 0) >= 0 ? <TrendingUp size={20} /> : <TrendingDown size={20} />}
              ${stockData.price?.change?.toFixed(2) || '0.00'} ({stockData.price?.changePercent?.toFixed(2) || '0.00'}%)
            </div>
          </div>
          <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4">
            <div className="text-sm text-gray-500 mb-1">Market Cap</div>
            <div className="text-2xl font-bold">{stockData.stats?.marketCap ? `$${(stockData.stats.marketCap / 1000000000).toFixed(2)}B` : 'N/A'}</div>
          </div>
        </div>
      )}

      {/* Performance Chart */}
      <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-6 flex-1">
        <h2 className="text-base font-semibold text-gray-900 dark:text-white mb-4">Price Performance (1 Year)</h2>
        {historicalData.length > 0 ? (
          <div className="h-96 relative">
            <svg className="w-full h-full" viewBox="0 0 800 300" preserveAspectRatio="none">
              <defs>
                <linearGradient id="priceGradient" x1="0%" y1="0%" x2="0%" y2="100%">
                  <stop offset="0%" stopColor="#ef4444" stopOpacity="0.3" />
                  <stop offset="100%" stopColor="#ef4444" stopOpacity="0.0" />
                </linearGradient>
              </defs>
              <polyline
                fill="url(#priceGradient)"
                stroke="none"
                points={historicalData
                  .map((point, i) => {
                    const x = (i / (historicalData.length - 1)) * 800;
                    const prices = historicalData.map(p => p.close || 0);
                    const maxVal = Math.max(...prices);
                    const minVal = Math.min(...prices);
                    const range = maxVal - minVal || 1;
                    const y = 300 - ((point.close - minVal) / range) * 280;
                    return `${x},${y}`;
                  })
                  .concat(['800,300', '0,300'])
                  .join(' ')}
              />
              <polyline
                fill="none"
                stroke="#ef4444"
                strokeWidth="2"
                points={historicalData
                  .map((point, i) => {
                    const x = (i / (historicalData.length - 1)) * 800;
                    const prices = historicalData.map(p => p.close || 0);
                    const maxVal = Math.max(...prices);
                    const minVal = Math.min(...prices);
                    const range = maxVal - minVal || 1;
                    const y = 300 - ((point.close - minVal) / range) * 280;
                    return `${x},${y}`;
                  })
                  .join(' ')}
              />
            </svg>
            <div className="flex justify-between text-xs text-gray-500 mt-2">
              <span>{historicalData[0]?.date || '1Y ago'}</span>
              <span>Today</span>
            </div>
            <div className="flex justify-between text-xs text-gray-500 mt-1">
              <span>${Math.min(...historicalData.map(p => p.close || 0)).toFixed(2)}</span>
              <span>${Math.max(...historicalData.map(p => p.close || 0)).toFixed(2)}</span>
            </div>
          </div>
        ) : (
          <div className="h-96 flex items-center justify-center">
            <div className="text-center text-gray-500">
              <div className="mb-2">No historical data available</div>
              <div className="text-sm">Finnhub API might be rate limited or no data for this symbol</div>
            </div>
          </div>
        )}
      </div>

      {/* Stock Details */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <div className="bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded p-4">
          <h3 className="font-semibold mb-3">Market Data</h3>
          <div className="space-y-2 text-sm">
            <div className="flex justify-between">
              <span className="text-gray-500">Symbol:</span>
              <span className="font-medium">{symbol}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-500">Day High:</span>
              <span className="font-medium">${stockData?.price?.h?.toFixed(2) || 'N/A'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-500">Day Low:</span>
              <span className="font-medium">${stockData?.price?.l?.toFixed(2) || 'N/A'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-500">52 Week High:</span>
              <span className="font-medium">${stockData?.stats?.['52WeekHigh']?.toFixed(2) || 'N/A'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-500">52 Week Low:</span>
              <span className="font-medium">${stockData?.stats?.['52WeekLow']?.toFixed(2) || 'N/A'}</span>
            </div>
          </div>
        </div>

        <div className="bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded p-4">
          <h3 className="font-semibold mb-3">Trading Information</h3>
          <div className="space-y-2 text-sm">
            <div className="flex justify-between">
              <span className="text-gray-500">Open:</span>
              <span className="font-medium">${stockData?.price?.o?.toFixed(2) || 'N/A'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-500">Previous Close:</span>
              <span className="font-medium">${stockData?.price?.pc?.toFixed(2) || 'N/A'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-500">Volume:</span>
              <span className="font-medium">{stockData?.stats?.volume?.toLocaleString() || 'N/A'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-500">Avg Volume:</span>
              <span className="font-medium">{stockData?.stats?.averageVolume?.toLocaleString() || 'N/A'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-500">P/E Ratio:</span>
              <span className="font-medium">{stockData?.stats?.peRatio?.toFixed(2) || 'N/A'}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
