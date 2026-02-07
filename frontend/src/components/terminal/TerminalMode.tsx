import { useState, useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { apiClient } from '@/api/client';
import { TerminalResponse } from '@/types';
import { Lightbulb, HelpCircle } from 'lucide-react';
import { useAppStore } from '@/store/appStore';

interface CommandHistory {
  command: string;
  response: TerminalResponse;
  timestamp: string;
}

export default function TerminalMode() {
  const navigate = useNavigate();
  const setPortfolio = useAppStore((state) => state.setPortfolio);
  const setMode = useAppStore((state) => state.setMode);
  const [input, setInput] = useState('');
  const [history, setHistory] = useState<CommandHistory[]>([]);
  const [commandHistory, setCommandHistory] = useState<string[]>([]);
  const [historyIndex, setHistoryIndex] = useState(-1);
  const [commands, setCommands] = useState<string[]>([]);
  const [suggestions, setSuggestions] = useState<string[]>([]);
  const [contextData, setContextData] = useState<any>(null);
  const [status, setStatus] = useState({ success: true, message: '', time: 0 });
  
  const inputRef = useRef<HTMLInputElement>(null);
  const historyEndRef = useRef<HTMLDivElement>(null);

  // Fetch available commands
  useEffect(() => {
    apiClient.getCommands().then((data) => {
      if (Array.isArray(data)) {
        setCommands(data);
      } else {
        setCommands(data.commands || []);
      }
    });
  }, []);

  // Auto-scroll to bottom
  useEffect(() => {
    historyEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [history]);

  const resolveRoute = (screen?: string) => {
    if (!screen) return null;
    const normalized = screen.toLowerCase();
    const mapping: Record<string, string> = {
      dashboard: '/portfolio',
      overview: '/overview',
      home: '/portfolio',
      risk: '/risk',
      research: '/research',
      journal: '/journal',
      agents: '/agents',
      behavior: '/behavior',
      market: '/explore',
      news: '/news',
      config: '/config',
    };
    return mapping[normalized] || null;
  };

  const refreshPortfolio = async () => {
    try {
      const portfolioData = await apiClient.getPortfolio();
      const positionsResponse = await apiClient.getPositions();
      const positionsData = positionsResponse?.value || positionsResponse || [];

      const positions = positionsData.map((pos: any) => ({
        id: pos.positionId,
        symbol: pos.ticker,
        quantity: Number(pos.quantity),
        entryPrice: Number(pos.avgCost),
        currentPrice: Number(pos.currentPrice),
        costBasis: Number(pos.totalCost),
        unrealizedPnL: Number(pos.unrealizedPnL),
        unrealizedPnLPercent: Number(pos.returnPercentage),
        riskScore: 0,
        assetType: pos.assetType,
        exchange: pos.exchange || ''
      }));

      setPortfolio({
        totalValue: Number(portfolioData.totalMarketValue) || 0,
        cash: 0,
        buyingPower: 0,
        marginUsed: 0,
        maintenanceMargin: 0,
        todayPnL: Number(portfolioData.unrealizedPnL) || 0,
        todayPnLPercent: Number(portfolioData.returnPercentage) || 0,
        riskScore: 0,
        positions,
      });
    } catch {
      // ignore refresh errors
    }
  };

  // Handle command execution
  const executeCommand = async (cmd: string) => {
    if (!cmd.trim()) return;

    const startTime = Date.now();
    
    try {
      const response = await apiClient.executeCommand(cmd);
      const endTime = Date.now();
      
      setHistory((prev) => [
        ...prev,
        {
          command: cmd,
          response,
          timestamp: new Date().toISOString(),
        },
      ]);

      setCommandHistory((prev) => [...prev, cmd]);
      setSuggestions(response.suggestions || []);
      setContextData(response.data);
      setStatus({
        success: response.success,
        message: response.success ? `✓ Success` : `✗ Error`,
        time: endTime - startTime,
      });

      if (response.success && response.screen) {
        const route = resolveRoute(response.screen);
        if (route) navigate(route);
      }

      if (response.success && cmd.toLowerCase().startsWith('portfolio ')) {
        if (cmd.toLowerCase().startsWith('portfolio add') || cmd.toLowerCase().startsWith('portfolio sell') || cmd.toLowerCase().startsWith('portfolio remove')) {
          await refreshPortfolio();
        }
      }

      if (response.success && cmd.toLowerCase().startsWith('mode set') && response.data?.defaultMode) {
        setMode(response.data.defaultMode);
      }
    } catch (error) {
      setHistory((prev) => [
        ...prev,
        {
          command: cmd,
          response: {
            success: false,
            output: `Error: ${error instanceof Error ? error.message : 'Unknown error'}`,
          },
          timestamp: new Date().toISOString(),
        },
      ]);
      setStatus({
        success: false,
        message: '✗ Error',
        time: Date.now() - startTime,
      });
    }

    setInput('');
    setHistoryIndex(-1);
  };

  // Handle keyboard shortcuts
  const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter') {
      executeCommand(input);
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      if (historyIndex < commandHistory.length - 1) {
        const newIndex = historyIndex + 1;
        setHistoryIndex(newIndex);
        setInput(commandHistory[commandHistory.length - 1 - newIndex]);
      }
    } else if (e.key === 'ArrowDown') {
      e.preventDefault();
      if (historyIndex > 0) {
        const newIndex = historyIndex - 1;
        setHistoryIndex(newIndex);
        setInput(commandHistory[commandHistory.length - 1 - newIndex]);
      } else if (historyIndex === 0) {
        setHistoryIndex(-1);
        setInput('');
      }
    } else if (e.key === 'Tab') {
      e.preventDefault();
      // Simple autocomplete
      const matchingCommands = commands.filter((cmd) =>
        cmd.startsWith(input)
      );
      if (matchingCommands.length === 1) {
        setInput(matchingCommands[0]);
      }
    } else if (e.ctrlKey && e.key === 'l') {
      e.preventDefault();
      setHistory([]);
      setContextData(null);
    }
  };

  // Render context panel data
  const renderContextData = () => {
    if (!contextData) return null;

    if (Array.isArray(contextData)) {
      // Render as table
      if (contextData.length === 0) return <div>No data</div>;
      
      const keys = Object.keys(contextData[0]);
      return (
        <div className="overflow-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-gray-600">
                {keys.map((key) => (
                  <th key={key} className="px-2 py-1 text-left font-semibold">
                    {key}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {contextData.map((row, idx) => (
                <tr key={idx} className="border-b border-gray-700">
                  {keys.map((key) => (
                    <td key={key} className="px-2 py-1">
                      {row[key]}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      );
    } else if (typeof contextData === 'object') {
      // Render as key-value pairs
      return (
        <div className="space-y-2">
          {Object.entries(contextData).map(([key, value]) => (
            <div key={key} className="flex justify-between">
              <span className="font-semibold">{key}:</span>
              <span>{String(value)}</span>
            </div>
          ))}
        </div>
      );
    }

    return <pre>{JSON.stringify(contextData, null, 2)}</pre>;
  };

  return (
    <div className="flex-1 flex bg-black text-green-400 font-mono text-sm">
      {/* Left Pane - Command History */}
      <div className="flex-1 flex flex-col">
        <div className="flex-1 overflow-auto p-4 custom-scrollbar">
          {history.map((entry, idx) => (
            <div key={idx} className="mb-4">
              <div className="flex items-center space-x-2 mb-1">
                <span className="text-blue-400">[{entry.timestamp.substring(11, 19)}]</span>
                <span className="text-yellow-400">&gt;</span>
                <span className="text-white">{entry.command}</span>
              </div>
              <div
                className={`pl-8 whitespace-pre-wrap ${
                  entry.response.success ? 'text-green-400' : 'text-red-400'
                }`}
              >
                {entry.response.output}
              </div>
            </div>
          ))}
          <div ref={historyEndRef} />
        </div>

        {/* Input Area */}
        <div className="border-t border-gray-700 p-4">
          {suggestions.length > 0 && (
            <div className="mb-2 flex flex-wrap gap-2">
              <Lightbulb size={16} className="text-yellow-400" />
              {suggestions.map((suggestion, idx) => (
                <button
                  key={idx}
                  onClick={() => setInput(suggestion)}
                  className="px-2 py-1 bg-gray-800 hover:bg-gray-700 rounded text-xs text-white"
                >
                  {suggestion}
                </button>
              ))}
            </div>
          )}
          
          <div className="flex items-center space-x-2">
            <span className="text-yellow-400">&gt;</span>
            <input
              ref={inputRef}
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={handleKeyDown}
              className="flex-1 bg-transparent outline-none text-green-400"
              placeholder="Enter command..."
              autoFocus
            />
          </div>
        </div>

        {/* Status Bar */}
        <div className="border-t border-gray-700 px-4 py-2 flex items-center justify-between text-xs">
          <div className="flex items-center space-x-4">
            <span className={status.success ? 'text-green-400' : 'text-red-400'}>
              {status.message}
            </span>
            {commandHistory.length > 0 && (
              <span className="text-gray-500">
                Last: {commandHistory[commandHistory.length - 1]}
              </span>
            )}
          </div>
          <div className="flex items-center space-x-4">
            <span className="text-gray-500">Response: {status.time}ms</span>
            <button
              onClick={() => {
                executeCommand('help');
              }}
              className="text-blue-400 hover:text-blue-300"
            >
              <HelpCircle size={14} />
            </button>
          </div>
        </div>
      </div>

      {/* Right Pane - Context Panel */}
      {contextData && (
        <div className="w-96 border-l border-gray-700 p-4 overflow-auto custom-scrollbar">
          <div className="text-gray-400 text-xs uppercase mb-4">Context Panel</div>
          <div className="text-white">{renderContextData()}</div>
        </div>
      )}
    </div>
  );
}
