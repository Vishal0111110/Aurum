// Core Operating Modes
export type OperatingMode = 'LIVE' | 'SIMULATION' | 'RESEARCH';

// Position Types
export interface Position {
  id: number;
  symbol: string;
  quantity: number;
  entryPrice: number;
  currentPrice: number;
  costBasis: number;
  unrealizedPnL: number;
  unrealizedPnLPercent: number;
  riskScore: number;
  assetType?: string;
  exchange?: string;
}

// Portfolio Data
export interface Portfolio {
  totalValue: number;
  cash: number;
  buyingPower: number;
  marginUsed: number;
  maintenanceMargin: number;
  todayPnL: number;
  todayPnLPercent: number;
  riskScore: number;
  positions: Position[];
}

// Market News
export interface MarketNewsDTO {
  id: number;
  headline: string;
  summary: string;
  source: string;
  url: string | null;
  publishedAt: string;
  symbols: string[];
  sentiment: 'Bullish' | 'Bearish' | 'Neutral' | null;
  relevanceScore: number;
}

// Market Reports
export interface MarketReportDTO {
  id: number;
  title: string;
  reportType: string;
  content: string;
  symbol: string;
  generatedAt: string;
  analyst: string | null;
  rating: 'BUY' | 'HOLD' | 'SELL' | null;
  priceTarget: string | null;
}

// Agent Types
export interface AgentAlert {
  id: number;
  agentType: 'RISK' | 'ALPHA' | 'DEVILS_ADVOCATE' | 'BEHAVIORAL';
  message: string;
  severity: 'HIGH' | 'MEDIUM' | 'LOW';
  timestamp: string;
}

// Risk Assessment
export interface RiskDecomposition {
  assetRisks: Record<string, AssetRisk>;
  aiInsights: AIRiskInsights;
  portfolioValue: number;
  positionCount: number;
}

export interface AssetRisk {
  exposurePercent: number;
  marketValue: number;
  unrealizedPnL: number;
  level: 'HIGH' | 'MEDIUM' | 'LOW';
  volatility: number;
  beta: number;
  var95: number;
  cvar95: number;
  sharpeRatio: number;
  concentrationRisk: number;
}

export interface AIRiskInsights {
  overallRisk: 'HIGH' | 'MODERATE' | 'LOW' | 'UNKNOWN';
  riskScore: number;
  portfolioVolatility: number;
  portfolioBeta: number;
  portfolioVaR: number;
  avgCorrelation: number;
  maxConcentration: number;
  sharpeRatio: number;
  maxDrawdown: number;
  insights: string[];
  recommendations: string[];
  analyzedAt: string;
}

export interface RiskNode {
  name: string;
  value: number;
  children?: RiskNode[];
}

// Research Hypothesis
export interface Hypothesis {
  id: number;
  name: string;
  objective: string;
  status: 'VALIDATING' | 'PAPER' | 'PASSED' | 'FAILED';
  createdAt: string;
  winRate?: number;
  sharpe?: number;
  maxDrawdown?: number;
}

// Decision Journal
export interface Decision {
  id: number;
  timestamp: string;
  symbol: string;
  action: string;
  intent: string;
  outcome: 'WIN' | 'LOSS' | 'PENDING';
  riskScore: number;
  pnl?: number;
  pnlPercent?: number;
}

// Terminal Command Types
export interface TerminalCommand {
  command: string;
  description: string;
  usage: string;
  category: string;
}

export interface TerminalResponse {
  success: boolean;
  output: string;
  data?: any;
  screen?: string;
  suggestions?: string[];
}

export interface TerminalShortcut {
  key: string;
  command: string;
  description: string;
}

// Configuration
export interface AppConfig {
  defaultMode: OperatingMode;
  autoRefreshInterval: number;
  riskLimits: RiskLimits;
  agentConfig: AgentConfig;
}

export interface RiskLimits {
  maxPositionSize: number;
  maxSectorExposure: number;
  maxSingleStockRisk: number;
  dailyLossLimit: number;
}

export interface AgentConfig {
  riskAgent: AgentSettings;
  alphaAgent: AgentSettings;
  devilsAdvocate: AgentSettings;
  behavioralAgent: AgentSettings;
}

export interface AgentSettings {
  active: boolean;
  sensitivity: 'LOW' | 'MEDIUM' | 'HIGH';
  updateFrequency: number;
}

// Behavioral Analytics
export interface BehaviorPattern {
  name: string;
  confidence: number;
  firstDetected: string;
  status: 'CONFIRMED' | 'SUSPECTED' | 'DISPUTED';
}

// UI State
export interface UIState {
  mode: OperatingMode;
  isTerminalMode: boolean;
  sidebarCollapsed: boolean;
  selectedScreen: string;
}
