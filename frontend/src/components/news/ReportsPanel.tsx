import { useState } from 'react';
import { MarketReportDTO } from '@/types';
import { formatRelativeTime } from '@/utils/helpers';

interface ReportsPanelProps {
  reports: MarketReportDTO[];
  onSelectReport: (report: MarketReportDTO) => void;
}

export default function ReportsPanel({ reports, onSelectReport }: ReportsPanelProps) {
  const [activeTab, setActiveTab] = useState<'recent' | 'by-symbol' | 'saved'>('recent');
  const [symbolFilter, setSymbolFilter] = useState('');
  const [ratingFilter, setRatingFilter] = useState<'all' | 'BUY' | 'HOLD' | 'SELL'>('all');

  const filteredReports = reports
    .filter((r) => (activeTab === 'by-symbol' && symbolFilter
      ? r.symbol.toLowerCase().includes(symbolFilter.toLowerCase())
      : true))
    .filter((r) => (ratingFilter === 'all' ? true : r.rating === ratingFilter));

  return (
    <div className="h-full flex flex-col">
      {/* Header with Tabs */}
      <div className="p-4 border-b border-gray-200/70 dark:border-gray-700/60">
        <div className="flex items-center justify-between mb-3">
          <div>
            <h3 className="text-base font-semibold text-gray-900 dark:text-white">Analyst Reports</h3>
            <p className="text-[11px] text-gray-500 dark:text-gray-400">{filteredReports.length} reports</p>
          </div>
          <select
            value={ratingFilter}
            onChange={(e) => setRatingFilter(e.target.value as 'all' | 'BUY' | 'HOLD' | 'SELL')}
            className="input"
          >
            <option value="all">All Ratings</option>
            <option value="BUY">BUY</option>
            <option value="HOLD">HOLD</option>
            <option value="SELL">SELL</option>
          </select>
        </div>
        
        <div className="flex space-x-4 text-sm">
          {(['recent', 'by-symbol', 'saved'] as const).map((tab) => (
            <button
              key={tab}
              onClick={() => setActiveTab(tab)}
              className={`pb-2 border-b-2 transition-colors capitalize ${
                activeTab === tab
                  ? 'border-red-600 text-red-600 font-semibold'
                  : 'border-transparent text-gray-600 dark:text-gray-400'
              }`}
            >
              {tab.replace('-', ' ')}
            </button>
          ))}
        </div>

        {activeTab === 'by-symbol' && (
          <input
            type="text"
            value={symbolFilter}
            onChange={(e) => setSymbolFilter(e.target.value)}
            placeholder="Enter symbol..."
            className="input mt-3 w-full"
          />
        )}
      </div>

      {/* Report Cards */}
      <div className="flex-1 overflow-auto custom-scrollbar p-4 space-y-3">
        {filteredReports.length === 0 ? (
          <div className="flex items-center justify-center h-64 text-gray-500">
            No reports found
          </div>
        ) : (
          filteredReports.map((report) => (
            <ReportCard
              key={report.id}
              report={report}
              onClick={() => onSelectReport(report)}
            />
          ))
        )}
      </div>
    </div>
  );
}

function ReportCard({ report, onClick }: { report: MarketReportDTO; onClick: () => void }) {
  const getRatingColor = (rating: string | null) => {
    switch (rating) {
      case 'BUY':
        return 'text-green-600 bg-green-50 dark:bg-green-900 dark:text-green-200';
      case 'SELL':
        return 'text-red-600 bg-red-50 dark:bg-red-900 dark:text-red-200';
      default:
        return 'text-gray-600 bg-gray-50 dark:bg-gray-700 dark:text-gray-200';
    }
  };

  return (
    <div
      onClick={onClick}
      className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-4 hover:border-red-500/40 transition-colors cursor-pointer"
    >
      <div className="space-y-3">
        {/* Symbol Badge */}
        <div className="flex items-center justify-between">
          <span className="px-3 py-1 bg-gray-100 dark:bg-gray-700/40 text-gray-700 dark:text-gray-200 text-xs font-bold rounded border border-gray-200/70 dark:border-gray-600/40">
            {report.symbol}
          </span>
          {report.rating && (
            <span className={`px-2 py-1 text-[11px] font-semibold rounded ${getRatingColor(report.rating)}`}>
              {report.rating}
            </span>
          )}
        </div>

        {/* Title */}
        <h4 className="text-sm font-semibold leading-tight text-gray-900 dark:text-white">{report.title}</h4>

        {/* Meta info */}
        <div className="flex items-center justify-between text-xs text-gray-500 dark:text-gray-400">
          <div className="flex flex-col space-y-1">
            {report.analyst && (
              <span className="font-medium">{report.analyst}</span>
            )}
            <span className="text-xs">{formatRelativeTime(report.generatedAt)}</span>
          </div>

          {report.priceTarget && (
            <div className="text-right">
              <div className="text-[11px] text-gray-500">Price Target</div>
              <div className="font-semibold text-emerald-600">{report.priceTarget}</div>
            </div>
          )}
        </div>

        {/* Report Type */}
        <div className="pt-2 border-t border-gray-200/70 dark:border-gray-700/60">
          <span className="text-[11px] text-gray-500">Type: {report.reportType}</span>
        </div>

        {/* Actions */}
        <div className="flex items-center gap-2">
          <button
            onClick={(e) => {
              e.stopPropagation();
              onClick();
            }}
            className="text-[11px] text-red-600 hover:text-red-700 font-semibold"
          >
            Open Report
          </button>
        </div>
      </div>
    </div>
  );
}
