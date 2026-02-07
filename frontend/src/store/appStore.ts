import { create } from 'zustand';
import type { OperatingMode, Portfolio, AgentAlert, MarketNewsDTO, RiskDecomposition } from '@/types';

interface AppState {
  // UI State
  mode: OperatingMode;
  isTerminalMode: boolean;
  sidebarCollapsed: boolean;
  selectedScreen: string;
  
  // Portfolio State
  portfolio: Portfolio | null;
  riskData: RiskDecomposition | null;
  loading: boolean;
  error: string | null;
  
  // Alerts & News
  alerts: AgentAlert[];
  unreadNewsCount: number;
  recentNews: MarketNewsDTO[];
  
  // Actions
  setMode: (mode: OperatingMode) => void;
  toggleTerminalMode: () => void;
  toggleSidebar: () => void;
  setSelectedScreen: (screen: string) => void;
  setPortfolio: (portfolio: Portfolio) => void;
  setRiskData: (riskData: RiskDecomposition | null) => void;
  setLoading: (loading: boolean) => void;
  setError: (error: string | null) => void;
  setAlerts: (alerts: AgentAlert[]) => void;
  setUnreadNewsCount: (count: number) => void;
  setRecentNews: (news: MarketNewsDTO[]) => void;
}

export const useAppStore = create<AppState>((set) => ({
  // Initial State
  mode: 'SIMULATION',
  isTerminalMode: false,
  sidebarCollapsed: false,
  selectedScreen: 'dashboard',
  portfolio: null,
  riskData: null,
  loading: false,
  error: null,
  alerts: [],
  unreadNewsCount: 0,
  recentNews: [],
  
  // Actions
  setMode: (mode) => set({ mode }),
  toggleTerminalMode: () => set((state) => ({ isTerminalMode: !state.isTerminalMode })),
  toggleSidebar: () => set((state) => ({ sidebarCollapsed: !state.sidebarCollapsed })),
  setSelectedScreen: (screen) => set({ selectedScreen: screen }),
  setPortfolio: (portfolio) => set({ portfolio }),
  setRiskData: (riskData) => set({ riskData }),
  setLoading: (loading) => set({ loading }),
  setError: (error) => set({ error }),
  setAlerts: (alerts) => set({ alerts }),
  setUnreadNewsCount: (count) => set({ unreadNewsCount: count }),
  setRecentNews: (news) => set({ recentNews: news }),
}));
