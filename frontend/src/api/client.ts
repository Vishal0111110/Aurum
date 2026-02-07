import axios, { AxiosInstance } from 'axios';

const API_BASE_URL = '/api/v1';

class ApiClient {
  private client: AxiosInstance;

  constructor() {
    this.client = axios.create({
      baseURL: API_BASE_URL,
      headers: {
        'Content-Type': 'application/json',
      },
      timeout: 30000,
    });

    // Request interceptor
    this.client.interceptors.request.use(
      (config) => {
        // Add auth token if available
        const token = localStorage.getItem('auth_token');
        if (token) {
          config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
      },
      (error) => Promise.reject(error)
    );

    // Response interceptor
    this.client.interceptors.response.use(
      (response) => response,
      (error) => {
        if (error.response?.status === 401) {
          // Handle unauthorized
          localStorage.removeItem('auth_token');
          window.location.href = '/login';
        }
        return Promise.reject(error);
      }
    );
  }

  // Portfolio APIs
  async getPortfolio() {
    const response = await this.client.get('/portfolio');
    return response.data;
  }

  async getPositions() {
    const response = await this.client.get('/portfolio/positions');
    return response.data;
  }

  async addPosition(data: any) {
    const response = await this.client.post('/portfolio/positions', data);
    return response.data;
  }

  async updatePosition(id: number, data: any) {
    const response = await this.client.put(`/portfolio/positions/${id}`, data);
    return response.data;
  }

  async deletePosition(id: number) {
    const response = await this.client.delete(`/portfolio/positions/${id}`);
    return response.data;
  }

  async sellPosition(data: any) {
    const response = await this.client.post('/portfolio/positions/sell', data);
    return response.data;
  }

  async getPerformance() {
    const response = await this.client.get('/portfolio/performance');
    return response.data;
  }

  async getPerformanceHistory(period: string = 'week') {
    const response = await this.client.get(`/portfolio/performance/history?period=${period}`);
    return response.data;
  }

  async getPositionPerformance(ticker: string) {
    const response = await this.client.get(`/portfolio/positions/${ticker}/performance`);
    return response.data;
  }

  // Market Data APIs
  async getStockData(symbol: string) {
    const response = await this.client.get(`/market/stock/${symbol}`);
    return response.data;
  }

  async getHistoricalQuotes(symbol: string) {
    // Get 1 year of daily historical data
    const toTimestamp = Math.floor(Date.now() / 1000);
    const fromTimestamp = toTimestamp - (365 * 24 * 60 * 60); // 1 year ago
    const response = await this.client.get(`/market/history/${symbol}/period`, {
      params: {
        fromTimestamp,
        toTimestamp,
        resolution: 'D'
      }
    });
    
    // Convert candle data to array of objects
    const candles = response.data;
    if (!candles || !candles.t || candles.t.length === 0) {
      return [];
    }
    
    return candles.t.map((timestamp: number, i: number) => ({
      date: new Date(timestamp * 1000).toLocaleDateString(),
      close: candles.c[i],
      high: candles.h[i],
      low: candles.l[i],
      open: candles.o[i],
      volume: candles.v[i]
    }));
  }

  // News APIs
  async getLatestNews() {
    const response = await this.client.get('/news/latest');
    return response.data;
  }

  async getRecentNews(hours: number = 24) {
    const response = await this.client.get(`/news/recent?hours=${hours}`);
    return response.data;
  }

  async getNewsForSymbol(symbol: string) {
    const response = await this.client.get(`/news/symbol/${symbol}`);
    return response.data;
  }

  async fetchNewsFromFinnhub(symbol: string, days: number = 7) {
    const response = await this.client.post(`/news/fetch/${symbol}?days=${days}`);
    return response.data;
  }

  async getLatestReports() {
    const response = await this.client.get('/news/reports/latest');
    return response.data;
  }

  async getReportsForSymbol(symbol: string) {
    const response = await this.client.get(`/news/reports/symbol/${symbol}`);
    return response.data;
  }

  // Risk APIs
  async getRiskDecomposition() {
    const response = await this.client.get('/risk/decomposition');
    return response.data;
  }

  async runStressTest(params: any) {
    const response = await this.client.post('/risk/stress-test', params);
    return response.data;
  }

  // Research APIs
  async getHypotheses(status?: string) {
    const url = status ? `/research/hypotheses?status=${status}` : '/research/hypotheses';
    const response = await this.client.get(url);
    return response.data;
  }

  async getHypothesis(id: number) {
    const response = await this.client.get(`/research/hypotheses/${id}`);
    return response.data;
  }

  async createHypothesis(data: any) {
    const response = await this.client.post('/research/hypotheses', data);
    return response.data;
  }

  async updateHypothesis(id: number, data: any) {
    const response = await this.client.put(`/research/hypotheses/${id}`, data);
    return response.data;
  }

  // Decision Journal APIs
  async getDecisions(limit: number = 50) {
    const response = await this.client.get(`/journal/decisions?limit=${limit}`);
    return response.data;
  }

  async getDecision(id: number) {
    const response = await this.client.get(`/journal/decisions/${id}`);
    return response.data;
  }

  async createDecision(data: any) {
    const response = await this.client.post('/journal/decisions', data);
    return response.data;
  }

  // Agent APIs
  async getAgentAlerts() {
    const response = await this.client.get('/agents/alerts');
    return response.data;
  }

  async refreshAgentAlerts() {
    const response = await this.client.post('/agents/alerts/refresh');
    return response.data;
  }

  async getComprehensiveInsights() {
    const response = await this.client.get('/agents/comprehensive-insights');
    return response.data;
  }

  async getAgentDebates() {
    const response = await this.client.get('/agents/debates');
    return response.data;
  }

  async getAgentAssessment(type: string) {
    const response = await this.client.get(`/agents/assessment/${type}`);
    return response.data;
  }

  async getArbitration() {
    const response = await this.client.get('/agents/arbitration');
    return response.data;
  }

  // Behavioral Analytics APIs
  async getBehaviorPatterns() {
    const response = await this.client.get('/behavior/patterns');
    return response.data;
  }

  async getBehaviorMetrics() {
    const response = await this.client.get('/behavior/metrics');
    return response.data;
  }

  async getBehaviorSummary(from?: string, to?: string) {
    const params = new URLSearchParams();
    if (from) params.append('from', from);
    if (to) params.append('to', to);
    const query = params.toString();
    const response = await this.client.get(`/behavior/summary${query ? `?${query}` : ''}`);
    return response.data;
  }

  async getBehaviorHeatmap(from?: string, to?: string) {
    const params = new URLSearchParams();
    if (from) params.append('from', from);
    if (to) params.append('to', to);
    const query = params.toString();
    const response = await this.client.get(`/behavior/heatmap${query ? `?${query}` : ''}`);
    return response.data;
  }

  // Market Reality APIs
  async getDataSources() {
    const response = await this.client.get('/market/sources');
    return response.data;
  }

  async getPriceConfidence(symbol: string) {
    const response = await this.client.get(`/market/price/${symbol}`);
    return response.data;
  }

  async refreshPriceFromYahoo(symbol: string) {
    const response = await this.client.get(`/market/price/${symbol}/refresh`);
    return response.data;
  }

  async getExecutions(limit: number = 10) {
    const response = await this.client.get(`/market/executions?limit=${limit}`);
    return response.data;
  }

  // Terminal APIs
  async executeCommand(command: string) {
    const response = await this.client.post('/terminal/execute', { command });
    return response.data;
  }

  async getCommands() {
    const response = await this.client.get('/terminal/commands');
    return response.data;
  }

  async getShortcuts() {
    const response = await this.client.get('/terminal/shortcuts');
    return response.data;
  }

  // Configuration APIs
  async getConfig() {
    const response = await this.client.get('/config');
    return response.data;
  }

  async updateConfig(data: any) {
    const response = await this.client.put('/config', data);
    return response.data;
  }

  // MarketAux Live News API - with 2-hour caching on backend
  async getLiveNews(symbols: string[], limit: number = 10) {
    try {
      if (!symbols || symbols.length === 0) {
        console.warn('No symbols provided to getLiveNews');
        return [];
      }

      // Build query string properly for Spring list parameter
      const symbolsParam = symbols.join(',');
      const url = `/news/marketaux/live?symbols=${encodeURIComponent(symbolsParam)}&limit=${limit}`;
      
      console.log(`Fetching live news from: ${url}`);
      const response = await this.client.get(url);
      console.log(`Live news response:`, response.data);
      return response.data || [];
    } catch (error: any) {
      console.error('Failed to fetch live news:', error?.response?.data || error.message);
      return [];
    }
  }

}

export const apiClient = new ApiClient();
