import { MarketReportDTO } from '@/types';
import { formatDate } from '@/utils/helpers';
import { X, FileDown, FileText } from 'lucide-react';

interface ReportDetailModalProps {
  report: MarketReportDTO;
  onClose: () => void;
}

export default function ReportDetailModal({ report, onClose }: ReportDetailModalProps) {
  const getRatingColor = (rating: string | null) => {
    switch (rating) {
      case 'BUY':
        return 'text-emerald-600 bg-emerald-50 dark:bg-emerald-900/30 dark:text-emerald-200';
      case 'SELL':
        return 'text-red-600 bg-red-50 dark:bg-red-900/30 dark:text-red-200';
      default:
        return 'text-gray-600 bg-gray-50 dark:bg-gray-700/40 dark:text-gray-200';
    }
  };

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-6">
      <div className="bg-white dark:bg-gray-800 rounded-xl shadow-xl max-w-4xl w-full max-h-[90vh] overflow-hidden flex flex-col">
        {/* Header */}
        <div className="p-6 border-b border-gray-200/70 dark:border-gray-700/70 flex items-start justify-between">
          <div className="flex-1">
            <div className="flex items-center space-x-3 mb-3">
              <span className="px-3 py-1 bg-gray-100 dark:bg-gray-700/40 text-gray-700 dark:text-gray-200 text-sm font-bold rounded border border-gray-200/70 dark:border-gray-600/40">
                {report.symbol}
              </span>
              {report.rating && (
                <span className={`px-3 py-1 text-xs font-semibold rounded ${getRatingColor(report.rating)}`}>
                  {report.rating}
                </span>
              )}
              {report.priceTarget && (
                <div className="px-3 py-1 bg-emerald-50 dark:bg-emerald-900/30 rounded">
                  <span className="text-[11px] text-gray-600 dark:text-gray-400">Target: </span>
                  <span className="font-bold text-emerald-600 dark:text-emerald-400">{report.priceTarget}</span>
                </div>
              )}
            </div>

            <h2 className="text-xl font-semibold mb-2 text-gray-900 dark:text-white">{report.title}</h2>
            
            <div className="flex items-center space-x-3 text-xs text-gray-500 dark:text-gray-400">
              {report.analyst && (
                <>
                  <span className="font-medium">{report.analyst}</span>
                  <span>•</span>
                </>
              )}
              <span>{report.reportType}</span>
              <span>•</span>
              <span>{formatDate(report.generatedAt, 'MMM dd, yyyy HH:mm')}</span>
            </div>
          </div>

          <button
            onClick={onClose}
            className="p-2 hover:bg-gray-100/70 dark:hover:bg-gray-700/60 rounded-full transition-colors"
          >
            <X size={20} />
          </button>
        </div>

        {/* Content */}
        <div className="flex-1 overflow-auto custom-scrollbar p-6">
          <div className="prose dark:prose-invert max-w-none">
            {report.content ? (
              <div className="whitespace-pre-wrap">{report.content}</div>
            ) : (
              <div className="p-8 border border-gray-200 dark:border-gray-700 rounded-lg text-center text-gray-500">
                Report summary/content would be displayed here
              </div>
            )}
          </div>

          {/* Historical Accuracy Section (Placeholder) */}
          <div className="mt-6 p-4 bg-gray-50/80 dark:bg-gray-900 rounded-lg">
            <h4 className="text-sm font-semibold mb-2 text-gray-900 dark:text-gray-100">Historical Accuracy</h4>
            <div className="text-xs text-gray-600 dark:text-gray-400">
              Analyst performance tracking would be shown here
            </div>
          </div>
        </div>

        {/* Footer Actions */}
        <div className="p-6 border-t border-gray-200/70 dark:border-gray-700/70 flex items-center justify-between">
          <button className="btn btn-primary flex items-center space-x-2">
            <FileText size={16} />
            <span>Create Research from Report</span>
          </button>

          <button className="btn btn-secondary flex items-center space-x-2">
            <FileDown size={16} />
            <span>Export PDF</span>
          </button>
        </div>
      </div>
    </div>
  );
}
