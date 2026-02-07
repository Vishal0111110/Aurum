import { useEffect, useState } from 'react';
import { apiClient } from '@/api/client';

type BasicConfig = {
  autoRefreshInterval: number;
  minimalNotifications: boolean;
  compactSidebar: boolean;
  showTimestamps: boolean;
  enableShortcuts: boolean;
};

export default function Configuration() {
  const [config, setConfig] = useState<BasicConfig>({
    autoRefreshInterval: 20,
    minimalNotifications: true,
    compactSidebar: false,
    showTimestamps: true,
    enableShortcuts: true,
  });
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    const loadConfig = async () => {
      try {
        setLoading(true);
        const data = await apiClient.getConfig();
        if (data) {
          setConfig({
            autoRefreshInterval: Math.round((data.autoRefreshInterval || 20000) / 1000),
            minimalNotifications: true,
            compactSidebar: false,
            showTimestamps: true,
            enableShortcuts: true,
          });
        }
      } catch {
        // ignore load errors for now
      } finally {
        setLoading(false);
      }
    };
    loadConfig();
  }, []);

  const handleSave = async () => {
    try {
      setSaving(true);
      setMessage(null);
      await apiClient.updateConfig({
        autoRefreshInterval: config.autoRefreshInterval * 1000,
      });
      setMessage('Settings saved');
    } catch {
      setMessage('Unable to save settings');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="h-full flex flex-col gap-5 p-5 overflow-auto">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white">Configuration</h1>
        <p className="text-sm text-gray-500 dark:text-gray-400 mt-1">
          Basic preferences for a clean, focused workspace.
        </p>
      </div>

      <div className="bg-white/90 dark:bg-gray-800/80 border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-5 max-w-2xl">
        <div className="space-y-4">
          <div>
            <label className="text-xs text-gray-500">Auto-refresh (seconds)</label>
            <input
              type="number"
              min={10}
              max={120}
              value={config.autoRefreshInterval}
              onChange={(e) => setConfig((prev) => ({ ...prev, autoRefreshInterval: Number(e.target.value) }))}
              className="input"
            />
          </div>

          <div className="flex items-center justify-between border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
            <div>
              <div className="text-sm font-semibold text-gray-900 dark:text-white">Minimal notifications</div>
              <div className="text-xs text-gray-500">Reduce non-critical alerts</div>
            </div>
            <input
              type="checkbox"
              checked={config.minimalNotifications}
              onChange={(e) => setConfig((prev) => ({ ...prev, minimalNotifications: e.target.checked }))}
              className="h-4 w-4"
            />
          </div>

          <div className="flex items-center justify-between border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
            <div>
              <div className="text-sm font-semibold text-gray-900 dark:text-white">Compact sidebar</div>
              <div className="text-xs text-gray-500">Save space for content</div>
            </div>
            <input
              type="checkbox"
              checked={config.compactSidebar}
              onChange={(e) => setConfig((prev) => ({ ...prev, compactSidebar: e.target.checked }))}
              className="h-4 w-4"
            />
          </div>

          <div className="flex items-center justify-between border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
            <div>
              <div className="text-sm font-semibold text-gray-900 dark:text-white">Show timestamps</div>
              <div className="text-xs text-gray-500">Display times in panels and logs</div>
            </div>
            <input
              type="checkbox"
              checked={config.showTimestamps}
              onChange={(e) => setConfig((prev) => ({ ...prev, showTimestamps: e.target.checked }))}
              className="h-4 w-4"
            />
          </div>

          <div className="flex items-center justify-between border border-gray-200/70 dark:border-gray-700/70 rounded-lg p-3">
            <div>
              <div className="text-sm font-semibold text-gray-900 dark:text-white">Keyboard shortcuts</div>
              <div className="text-xs text-gray-500">Enable quick navigation keys</div>
            </div>
            <input
              type="checkbox"
              checked={config.enableShortcuts}
              onChange={(e) => setConfig((prev) => ({ ...prev, enableShortcuts: e.target.checked }))}
              className="h-4 w-4"
            />
          </div>
        </div>

        <div className="flex items-center gap-3 mt-5">
          <button
            onClick={handleSave}
            disabled={saving || loading}
            className="px-4 py-2 rounded-lg text-xs font-semibold uppercase tracking-wide border transition-colors bg-red-600 text-white border-red-600 hover:bg-red-700 disabled:opacity-50"
          >
            {saving ? 'Saving…' : 'Save changes'}
          </button>
          {message && <span className="text-xs text-gray-500">{message}</span>}
        </div>
      </div>
    </div>
  );
}
