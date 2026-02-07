import { MarketNewsDTO } from '@/types';
import { formatRelativeTime, getSentimentColor, getRelevanceStars } from '@/utils/helpers';
import { ExternalLink } from 'lucide-react';

interface NewsFeedProps {
  news: MarketNewsDTO[];
  loading: boolean;
  autoRefresh: boolean;
  setAutoRefresh: (value: boolean) => void;
  onSelectNews: (news: MarketNewsDTO) => void;
}

export default function NewsFeed({
  news,
  loading,
  autoRefresh,
  setAutoRefresh,
  onSelectNews,
}: NewsFeedProps) {
  // Sentiment icon helper - available for future use
  // const getSentimentIcon = (sentiment: string | null) => {
  //   switch (sentiment) {
  //     case 'Bullish':
  //       return '🟢';
  //     case 'Bearish':
  //       return '🔴';
  //     default:
  //       return '⚪';
  //   }
  // };

  return (
    <div className="h-full flex flex-col">
      {/* Header */}
      <div className="p-4 border-b border-gray-200/70 dark:border-gray-700/60 flex items-center justify-between">
        <div>
          <h3 className="text-base font-semibold text-gray-900 dark:text-white">News Feed</h3>
          <p className="text-[11px] text-gray-500 dark:text-gray-400">{news.length} stories</p>
        </div>
        <label className="flex items-center space-x-2 text-[11px] text-gray-500 dark:text-gray-400">
          <input
            type="checkbox"
            checked={autoRefresh}
            onChange={(e) => setAutoRefresh(e.target.checked)}
            className="rounded"
          />
          <span>Auto-refresh</span>
        </label>
      </div>

      {/* News Cards */}
      <div className="flex-1 overflow-auto custom-scrollbar p-4 space-y-3">
        {loading && news.length === 0 ? (
          <div className="flex items-center justify-center h-64 text-gray-500">
            Loading news...
          </div>
        ) : news.length === 0 ? (
          <div className="flex items-center justify-center h-64 text-gray-500">
            No news found
          </div>
        ) : (
          news.map((item) => (
            <NewsCard key={item.id} news={item} onClick={() => onSelectNews(item)} />
          ))
        )}
      </div>
    </div>
  );
}

function NewsCard({ news, onClick }: { news: MarketNewsDTO; onClick: () => void }) {
  const stars = getRelevanceStars(news.relevanceScore);

  return (
    <div
      onClick={onClick}
      className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4 hover:border-red-500/40 transition-colors cursor-pointer"
    >
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0 flex-1">
          <h4 className="text-sm font-semibold leading-snug text-gray-900 dark:text-white">
            {news.headline}
          </h4>
          {news.summary && (
            <p className="mt-1.5 text-xs text-gray-600 dark:text-gray-400 line-clamp-2">
              {news.summary}
            </p>
          )}
          <div className="mt-2 flex flex-wrap items-center gap-2 text-[11px] text-gray-500 dark:text-gray-400">
            <span className="font-semibold text-gray-700 dark:text-gray-200">{news.source}</span>
            <span className="text-gray-300">•</span>
            <span>{formatRelativeTime(news.publishedAt)}</span>
            {news.url && <ExternalLink size={12} />}
          </div>
        </div>
        <div className="flex flex-col items-end gap-2">
          <div className="text-[11px] text-gray-500">Relevance</div>
          <div className="text-xs">
            {'⭐'.repeat(stars.full)}
            {'☆'.repeat(stars.empty)}
          </div>
          <div className="text-[11px] text-gray-500">{news.relevanceScore}/100</div>
        </div>
      </div>

      {news.symbols.length > 0 && (
        <div className="mt-3 flex flex-wrap gap-2">
          {news.symbols.map((symbol) => (
            <span
              key={symbol}
              className="px-2 py-1 bg-gray-100 dark:bg-gray-700/40 text-gray-700 dark:text-gray-200 text-[11px] font-semibold rounded-full border border-gray-200/70 dark:border-gray-600/40"
            >
              {symbol}
            </span>
          ))}
        </div>
      )}

      <div className="mt-3 flex items-center justify-between pt-2 border-t border-gray-200/70 dark:border-gray-700/60">
        <div className="flex items-center gap-2 text-[11px] text-gray-500 dark:text-gray-400">
          <span>Sentiment</span>
          <span className="font-semibold" style={{ color: getSentimentColor(news.sentiment) }}>
            {news.sentiment || 'Neutral'}
          </span>
        </div>
        <div className="flex items-center gap-3">
          <button
            onClick={(e) => {
              e.stopPropagation();
              onClick();
            }}
            className="text-[11px] text-red-600 hover:text-red-700 font-semibold"
          >
            Read Full
          </button>
          {news.url && (
            <a
              href={news.url}
              target="_blank"
              rel="noreferrer"
              onClick={(e) => e.stopPropagation()}
              className="text-[11px] text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-200 font-semibold"
            >
              Open Source
            </a>
          )}
        </div>
      </div>
    </div>
  );
}
