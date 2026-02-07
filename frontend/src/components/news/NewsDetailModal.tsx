import { MarketNewsDTO } from '@/types';
import { formatDate, getSentimentColor, getRelevanceStars } from '@/utils/helpers';
import { X, ExternalLink, BookmarkPlus, FileText, Share } from 'lucide-react';

interface NewsDetailModalProps {
  news: MarketNewsDTO;
  onClose: () => void;
}

export default function NewsDetailModal({ news, onClose }: NewsDetailModalProps) {
  const stars = getRelevanceStars(news.relevanceScore);

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-6">
      <div className="bg-white dark:bg-gray-800 rounded-xl shadow-xl max-w-3xl w-full max-h-[90vh] overflow-hidden flex flex-col">
        {/* Header */}
        <div className="p-6 border-b border-gray-200/70 dark:border-gray-700/70 flex items-start justify-between">
          <div className="flex-1">
            <h2 className="text-xl font-semibold mb-2 text-gray-900 dark:text-white">{news.headline}</h2>
            <div className="flex items-center space-x-3 text-xs text-gray-500 dark:text-gray-400">
              <span className="font-medium">{news.source}</span>
              <span>•</span>
              <span>{formatDate(news.publishedAt, 'MMM dd, yyyy HH:mm')}</span>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-2 hover:bg-gray-100/70 dark:hover:bg-gray-700/60 rounded-full transition-colors"
          >
            <X size={20} />
          </button>
        </div>

        {/* Related Symbols */}
        {news.symbols.length > 0 && (
          <div className="px-6 py-3 bg-gray-50/80 dark:bg-gray-900 border-b border-gray-200/70 dark:border-gray-700/70">
            <div className="text-[11px] text-gray-500 mb-2">Related</div>
            <div className="flex flex-wrap gap-2">
              {news.symbols.map((symbol) => (
                <span
                  key={symbol}
                  className="px-3 py-1 bg-gray-100 dark:bg-gray-700/40 text-gray-700 dark:text-gray-200 text-xs font-semibold rounded-full border border-gray-200/70 dark:border-gray-600/40"
                >
                  {symbol}
                </span>
              ))}
            </div>
          </div>
        )}

        {/* Content */}
        <div className="flex-1 overflow-auto custom-scrollbar p-6">
          {/* Summary */}
          {news.summary && (
            <div className="mb-6">
              <p className="text-gray-700 dark:text-gray-300 leading-relaxed">
                {news.summary}
              </p>
            </div>
          )}

          {/* Sentiment & Relevance */}
          <div className="flex items-center space-x-6 mb-6 p-4 bg-gray-50/80 dark:bg-gray-900 rounded-lg">
            <div className="flex items-center space-x-2">
              <span className="text-xs text-gray-500">Sentiment</span>
              <span className="font-semibold text-sm" style={{ color: getSentimentColor(news.sentiment) }}>
                {news.sentiment || 'Neutral'}
              </span>
            </div>

            <div className="flex items-center space-x-2">
              <span className="text-xs text-gray-500">Relevance</span>
              <span className="text-sm">
                {'⭐'.repeat(stars.full)}
                {'☆'.repeat(stars.empty)}
              </span>
              <span className="text-xs font-semibold">{news.relevanceScore}/100</span>
            </div>
          </div>

          {/* Placeholder for full article */}
          <div className="p-4 border border-gray-200/70 dark:border-gray-700/70 rounded-lg text-center text-gray-500 text-sm">
            Full article content would be displayed here
          </div>
        </div>

        {/* Footer Actions */}
        <div className="p-6 border-t border-gray-200/70 dark:border-gray-700/70 flex items-center justify-between">
          <div className="flex space-x-3">
            <button className="btn btn-secondary flex items-center space-x-2">
              <BookmarkPlus size={16} />
              <span>Add to Watchlist</span>
            </button>
            <button className="btn btn-secondary flex items-center space-x-2">
              <FileText size={16} />
              <span>Create Research</span>
            </button>
            <button className="btn btn-secondary flex items-center space-x-2">
              <FileText size={16} />
              <span>Journal Entry</span>
            </button>
          </div>

          <div className="flex space-x-2">
            <button className="btn btn-secondary flex items-center space-x-2">
              <Share size={16} />
              <span>Share</span>
            </button>
            {news.url && (
              <a
                href={news.url}
                target="_blank"
                rel="noopener noreferrer"
                className="btn btn-primary flex items-center space-x-2"
              >
                <ExternalLink size={16} />
                <span>Read Original</span>
              </a>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
