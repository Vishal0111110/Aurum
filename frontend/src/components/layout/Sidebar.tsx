import { useNavigate, useLocation } from 'react-router-dom';
import { useAppStore } from '@/store/appStore';
import { NAVIGATION_ITEMS, DATA_STATUS } from '@/utils/constants';
import { formatTime } from '@/utils/helpers';

export default function Sidebar() {
  const navigate = useNavigate();
  const location = useLocation();
  const { sidebarCollapsed, toggleSidebar } = useAppStore();

  const isActive = (path: string) => {
    // Only highlight '/' for TitlePage, not for /overview
    if (path === '/' && location.pathname === '/') {
      return true;
    }
    return location.pathname === path;
  };

  return (
    <div
      className={`${
        sidebarCollapsed ? 'w-10' : 'w-64'
      } bg-white/90 dark:bg-gray-800/80 border-r border-gray-200/70 dark:border-gray-700/70 flex flex-col transition-all duration-300`}
    >
      {/* Navigation Items */}
      <nav className="flex-1 py-4 overflow-y-auto custom-scrollbar">
        {NAVIGATION_ITEMS.map((item) => (
          <button
            key={item.id}
            onClick={() => navigate(item.path)}
            className={`w-full flex items-center px-4 py-3 text-left transition-colors ${
              isActive(item.path)
                ? 'bg-red-50/80 dark:bg-red-500/10 text-red-600 dark:text-red-300 border-r-2 border-red-500'
                : 'text-gray-700 dark:text-gray-300 hover:bg-gray-50/80 dark:hover:bg-gray-700/60'
            }`}
            title={sidebarCollapsed ? item.label : undefined}
          >
            {!sidebarCollapsed && (
              <span className="text-sm font-medium">{item.label}</span>
            )}
          </button>
        ))}
      </nav>

      {/* Bottom Section */}
      <div className="border-t border-gray-200/70 dark:border-gray-700/70 p-4">
        {!sidebarCollapsed && (
          <div className="space-y-2 mb-3">
            <div className="flex items-center space-x-2 text-xs">
              <span className="text-gray-600 dark:text-gray-400">
                {DATA_STATUS.LIVE.label}
              </span>
            </div>
            <div className="text-xs text-gray-500">
              Last Update: {formatTime(new Date().toISOString())}
            </div>
          </div>
        )}

        <button
          onClick={toggleSidebar}
          className="w-full flex items-center justify-center py-2 text-gray-600 dark:text-gray-400 hover:bg-gray-100/70 dark:hover:bg-gray-700/60 rounded-lg transition-colors"
          title={sidebarCollapsed ? 'Expand sidebar' : 'Collapse sidebar'}
        >
          <span className="text-lg">
            {sidebarCollapsed ? '>' : '<'}
          </span>
        </button>
      </div>
    </div>
  );
}
