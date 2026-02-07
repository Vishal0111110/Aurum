import { X } from 'lucide-react';

interface ChartDetailModalProps {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  data: Array<{
    name: string;
    value: number;
    percentage?: number;
    level?: string;
    color?: string;
  }>;
  viewType?: 'allocation' | 'risk' | 'distribution';
}

const getRiskBadgeColor = (level?: string) => {
  switch (level) {
    case 'HIGH':
      return 'bg-red-100 text-red-800 dark:bg-red-900/30 dark:text-red-400';
    case 'MEDIUM':
      return 'bg-yellow-100 text-yellow-800 dark:bg-yellow-900/30 dark:text-yellow-400';
    case 'LOW':
      return 'bg-green-100 text-green-800 dark:bg-green-900/30 dark:text-green-400';
    default:
      return 'bg-gray-100 text-gray-800 dark:bg-gray-700 dark:text-gray-300';
  }
};

export default function ChartDetailModal({ 
  isOpen, 
  onClose, 
  title, 
  data,
  viewType = 'allocation' 
}: ChartDetailModalProps) {
  if (!isOpen) return null;

  const totalValue = data.reduce((sum, item) => sum + item.value, 0);

  return (
    <div 
      className="fixed inset-0 bg-black/20 flex items-center justify-center z-50 p-4"
      onClick={onClose}
    >
      <div 
        className="bg-white dark:bg-gray-800 rounded-xl w-full max-w-sm max-h-[80vh] overflow-hidden flex flex-col border border-gray-200 dark:border-gray-700 animate-in zoom-in-95 duration-200"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="border-b border-gray-100 dark:border-gray-700 px-5 py-3 flex items-center justify-between flex-shrink-0">
          <h2 className="text-sm font-semibold text-gray-900 dark:text-gray-100">{title}</h2>
          <button
            onClick={onClose}
            className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded transition-colors"
          >
            <X size={18} className="text-gray-500 dark:text-gray-400" />
          </button>
        </div>

        {/* Content */}
        <div className="flex-1 overflow-y-auto">
          {/* Quick Stats */}
          <div className="px-5 py-3 border-b border-gray-100 dark:border-gray-700">
            <div className="grid grid-cols-3 gap-2">
              <div className="text-center">
                <p className="text-xs text-gray-500 dark:text-gray-400">Total</p>
                <p className="text-sm font-semibold text-gray-900 dark:text-gray-100 mt-0.5">
                  ${(totalValue / 1000).toFixed(1)}k
                </p>
              </div>
              <div className="text-center">
                <p className="text-xs text-gray-500 dark:text-gray-400">Items</p>
                <p className="text-sm font-semibold text-gray-900 dark:text-gray-100 mt-0.5">{data.length}</p>
              </div>
              <div className="text-center">
                <p className="text-xs text-gray-500 dark:text-gray-400">Avg</p>
                <p className="text-sm font-semibold text-gray-900 dark:text-gray-100 mt-0.5">
                  ${((totalValue / data.length) / 1000).toFixed(1)}k
                </p>
              </div>
            </div>
          </div>

          {/* List */}
          <div className="divide-y divide-gray-100 dark:divide-gray-700">
            {data
              .sort((a, b) => b.value - a.value)
              .map((item, idx) => {
                const percentage = totalValue > 0 ? (item.value / totalValue) * 100 : 0;
                return (
                  <div key={idx} className="px-5 py-2.5 hover:bg-gray-50 dark:hover:bg-gray-700/50 transition-colors">
                    <div className="flex items-center justify-between mb-1.5">
                      <div className="flex items-center gap-2 flex-1 min-w-0">
                        {item.color && (
                          <div
                            className="w-2.5 h-2.5 rounded-full flex-shrink-0"
                            style={{ backgroundColor: item.color }}
                          />
                        )}
                        <span className="text-sm font-medium text-gray-900 dark:text-gray-100 truncate">{item.name}</span>
                        {item.level && (
                          <span className={`text-xs px-1.5 py-0.5 rounded font-medium flex-shrink-0 ${getRiskBadgeColor(item.level)}`}>
                            {item.level}
                          </span>
                        )}
                      </div>
                      <span className="text-sm font-semibold text-gray-900 dark:text-gray-100 ml-2 flex-shrink-0">
                        {percentage.toFixed(1)}%
                      </span>
                    </div>
                    <div className="w-full h-1.5 bg-gray-200 dark:bg-gray-600 rounded-full overflow-hidden">
                      <div
                        className="h-full rounded-full transition-all duration-300"
                        style={{ 
                          width: `${Math.min(percentage, 100)}%`,
                          backgroundColor: item.color || '#3b82f6'
                        }}
                      />
                    </div>
                  </div>
                );
              })}
          </div>
        </div>
      </div>
    </div>
  );
}
