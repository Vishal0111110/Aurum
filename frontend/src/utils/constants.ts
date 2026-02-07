export const OPERATING_MODES = {
  LIVE: {
    value: 'LIVE' as const,
    label: 'LIVE',
    color: '#b91c1c',      // deep red (HSBC-style)
    darkColor: '#7f1d1d',
    badge: ' LIVE CAPITAL',
    borderClass: 'border-red-500',
  },
  SIMULATION: {
    value: 'SIMULATION' as const,
    label: 'SIMULATION',
    color: '#b91c1c',
    darkColor: '#7f1d1d',
    badge: '[SIMULATION]',
    borderClass: 'border-blue-500',
  },
  RESEARCH: {
    value: 'RESEARCH' as const,
    label: 'RESEARCH',
    color: '#8b5cf6',
    darkColor: '#7c3aed',
    badge: '[RESEARCH]',
    borderClass: 'border-purple-500',
  },
} as const;

export const SENTIMENT_COLORS = {
  Bullish: '#10b981',
  Bearish: '#ef4444',
  Neutral: '#6b7280',
} as const;

export const NAVIGATION_ITEMS = [
  { id: 'overview', label: 'Portfolio Overview', path: '/overview' },
  { id: 'holdings',  label: 'Holdings', path: '/portfolio' },
  { id: 'explore', label: 'Explore', path: '/explore' },
  { id: 'risk',  label: 'Risk Decomposition', path: '/risk' },
  { id: 'agents', label: 'Agent Advisory', path: '/agents' },
  { id: 'journal',  label: 'Decision Journal', path: '/journal' },
  { id: 'behavior', label: 'Behavioral Analytics', path: '/behavior' },
  { id: 'news',  label: 'Market News & Reports', path: '/news' },
  { id: 'config', label: 'Configuration', path: '/config' },
  { id: 'research',  label: 'Research Lab', path: '/research' },
] as const;

export const KEYBOARD_SHORTCUTS = {
  'Ctrl+P': { command: 'portfolio positions', description: 'Quick position list' },
  'Ctrl+J': { command: 'open journal', description: 'Decision Journal' },
  'Ctrl+R': { command: 'open research', description: 'Research Lab' },
  'Ctrl+N': { command: 'news latest', description: 'Market News' },
  'Ctrl+K': { command: 'help', description: 'Show all commands' },
  'Ctrl+`': { command: 'toggle terminal', description: 'Toggle Terminal Mode' },
  'Ctrl+/': { command: 'shortcuts', description: 'Show shortcuts' },
  Esc: { command: 'clear', description: 'Clear input / close overlay' },
} as const;

export const AUTO_REFRESH_INTERVAL = 30000; // 30 seconds

export const DATA_STATUS = {
  LIVE: { icon: '🟢', label: 'Live', color: 'text-green-500' },
  DELAYED: { icon: '🟡', label: 'Delayed', color: 'text-yellow-500' },
  STALE: { icon: '🔴', label: 'Stale', color: 'text-red-500' },
} as const;

export const RISK_LEVELS = {
  LOW: { range: [0, 33], color: 'bg-green-500', label: 'Low' },
  MEDIUM: { range: [34, 66], color: 'bg-yellow-500', label: 'Medium' },
  HIGH: { range: [67, 100], color: 'bg-red-500', label: 'High' },
} as const;

export const AGENT_TYPES = {
  RISK: {  label: 'Risk Agent', color: 'text-red-500' },
  ALPHA: { label: 'Alpha Agent', color: 'text-red-600' },
  DEVILS_ADVOCATE: {  label: "Devil's Advocate", color: 'text-orange-500' },
  BEHAVIORAL: {  label: 'Behavioral Agent', color: 'text-purple-500' },
} as const;

export const TIME_RANGES = [
  { value: 'intraday', label: 'Intraday' },
  { value: 'today', label: 'Today' },
  { value: 'week', label: 'Week' },
  { value: 'month', label: 'Month' },
  { value: 'ytd', label: 'YTD' },
  { value: 'all', label: 'All Time' },
] as const;
