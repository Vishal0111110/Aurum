import { useState, useEffect } from 'react';
import { apiClient } from '@/api/client';
import { MarketNewsDTO } from '@/types';
import { RefreshCw, Search, Download } from 'lucide-react';
import NewsFeed from '@/components/news/NewsFeed';
import NewsDetailModal from '@/components/news/NewsDetailModal';

export default function MarketNews() {
  const [news, setNews] = useState<MarketNewsDTO[]>([]);
  
  const [loading, setLoading] = useState(false);
  const [timeRange, setTimeRange] = useState('24');
  const [filter, setFilter] = useState('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [autoRefresh, setAutoRefresh] = useState(true);
  const [selectedNews, setSelectedNews] = useState<MarketNewsDTO | null>(null);
  
  const [sortBy, setSortBy] = useState<'latest' | 'relevance'>('latest');
  const [lastUpdated, setLastUpdated] = useState<Date | null>(null);

  // Fetch news
  const fetchData = async () => {
    setLoading(true);
    try {
      const newsData = await apiClient.getRecentNews(parseInt(timeRange));
      setNews(newsData);
      setLastUpdated(new Date());
    } catch (error) {
      console.error('Failed to fetch news:', error);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, [timeRange]);

  // Auto-refresh every 5 minutes
  useEffect(() => {
    if (!autoRefresh) return;
    
    const interval = setInterval(fetchData, 5 * 60 * 1000);
    return () => clearInterval(interval);
  }, [autoRefresh, timeRange]);

  // Filter news
  const filteredNews = news.filter((item) => {
    if (filter === 'holdings') {
      // TODO: Filter by portfolio holdings
      return true;
    }
    if (filter === 'watchlist') {
      // TODO: Filter by watchlist
      return true;
    }
    if (filter === 'high-impact') {
      return item.relevanceScore >= 80;
    }
    if (searchQuery) {
      return item.headline.toLowerCase().includes(searchQuery.toLowerCase()) ||
        item.symbols.some(sym => sym.toLowerCase().includes(searchQuery.toLowerCase()));
    }
    return true;
  }).sort((a, b) => {
    if (sortBy === 'relevance') {
      return (b.relevanceScore || 0) - (a.relevanceScore || 0);
    }
    return new Date(b.publishedAt).getTime() - new Date(a.publishedAt).getTime();
  });

  return (
    <div className="h-full flex flex-col">
      {/* Top Action Bar */}
      <div className="bg-white/90 dark:bg-gray-800/80 border-b border-gray-200/70 dark:border-gray-700/70 px-6 py-4">
        <div className="flex items-start justify-between gap-6">
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white">Market News</h1>
            <p className="text-sm text-gray-500 dark:text-gray-400">Live headlines and intelligence updates.</p>
            <div className="flex items-center gap-3 text-[11px] text-gray-400 mt-2">
              <span>{filteredNews.length} headlines</span>
              {lastUpdated && (
                <>
                  <span>•</span>
                  <span>Updated {lastUpdated.toLocaleTimeString()}</span>
                </>
              )}
            </div>
          </div>
          <div className="flex items-center gap-2">
            <button
              onClick={fetchData}
              disabled={loading}
              className="px-4 py-2 text-xs font-semibold uppercase tracking-wide rounded-lg bg-red-600 text-white border border-red-600 hover:bg-red-700 disabled:opacity-50 flex items-center gap-2"
            >
              <RefreshCw size={14} className={loading ? 'animate-spin' : ''} />
              {loading ? 'Refreshing' : 'Refresh'}
            </button>
            <button className="btn btn-secondary flex items-center space-x-2">
              <Download size={14} />
              <span>Export</span>
            </button>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-3 mt-4">
          <select
            value={timeRange}
            onChange={(e) => setTimeRange(e.target.value)}
            className="input"
          >
            <option value="1">Last 1 Hour</option>
            <option value="6">Last 6 Hours</option>
            <option value="24">Last 24 Hours</option>
            <option value="48">Last 48 Hours</option>
            <option value="168">Last Week</option>
          </select>

          <select
            value={sortBy}
            onChange={(e) => setSortBy(e.target.value as 'latest' | 'relevance')}
            className="input"
          >
            <option value="latest">Sort: Latest</option>
            <option value="relevance">Sort: Relevance</option>
          </select>

          <div className="flex flex-wrap gap-2">
            {['all', 'holdings', 'watchlist', 'high-impact'].map((f) => (
              <button
                key={f}
                onClick={() => setFilter(f)}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold uppercase tracking-wide border transition-colors ${
                  filter === f
                    ? 'bg-red-600 text-white border-red-600'
                    : 'bg-white/80 text-gray-700 border-gray-200/70 hover:border-red-500/40 dark:bg-gray-900/40 dark:text-gray-200 dark:border-gray-700/70'
                }`}
              >
                {f.replace('-', ' ')}
              </button>
            ))}
          </div>

          <div className="relative ml-auto">
            <Search
              className="absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400"
              size={16}
            />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search headlines, symbols, analysts..."
              className="pl-10 input w-72"
            />
          </div>
        </div>
      </div>

      {/* Main Content - 2 Column Layout */}
      <div className="flex-1 overflow-hidden">
        <NewsFeed
          news={filteredNews}
          loading={loading}
          autoRefresh={autoRefresh}
          setAutoRefresh={setAutoRefresh}
          onSelectNews={setSelectedNews}
        />
      </div>

      {/* Bottom Status Bar */}
      <div className="bg-white/90 dark:bg-gray-800/80 border-t border-gray-200/70 dark:border-gray-700/70 px-6 py-3">
        <div className="flex items-center justify-between text-sm">
          <div className="flex items-center space-x-6">
            <span>
              <span className="text-gray-500">News Sources:</span>{' '}
              <span className="font-semibold text-green-500">5 connected</span>
            </span>
            <span>
              <span className="text-gray-500">Last Update:</span>{' '}
              <span className="font-semibold">{new Date().toLocaleTimeString()}</span>
            </span>
          </div>
          <span className="text-gray-500">
            Unread: <span className="font-semibold">{filteredNews.length}</span> items
          </span>
        </div>
      </div>

      {/* Modals */}
      {selectedNews && (
        <NewsDetailModal
          news={selectedNews}
          onClose={() => setSelectedNews(null)}
        />
      )}
      
    </div>
  );
}
