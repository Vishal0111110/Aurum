const API_BASE_URL = 'https://www.alphavantage.co/query';

export interface AlphaVantageDailyBar {
  date: string;
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
}

export interface AlphaVantageQuote {
  symbol: string;
  price: number;
  change?: number;
  changePercent?: number;
  timestamp?: string;
}

export interface AlphaVantageSearchResult {
  symbol: string;
  name: string;
  type?: string;
  region?: string;
  currency?: string;
  matchScore?: number;
}

type OutputSize = 'compact' | 'full';

type CacheEntry<T> = {
  value: T;
  expiresAt: number;
};

const DEFAULT_TTL_MS = 5 * 60 * 1000;

class AlphaVantageClient {
  private cache = new Map<string, CacheEntry<any>>();

  private get apiKey() {
    return import.meta.env.VITE_ALPHA_VANTAGE_API_KEY || 'demo';
  }

  private getFromCache<T>(key: string): T | null {
    const entry = this.cache.get(key);
    if (entry && entry.expiresAt > Date.now()) {
      return entry.value as T;
    }
    if (entry) {
      this.cache.delete(key);
    }
    return null;
  }

  private setCache<T>(key: string, value: T, ttlMs: number = DEFAULT_TTL_MS) {
    this.cache.set(key, { value, expiresAt: Date.now() + ttlMs });
  }

  clearCache() {
    this.cache.clear();
  }

  private async request(params: Record<string, string>) {
    const url = new URL(API_BASE_URL);
    Object.entries(params).forEach(([key, value]) => url.searchParams.set(key, value));
    const response = await fetch(url.toString());

    if (!response.ok) {
      throw new Error(`Alpha Vantage request failed: ${response.status}`);
    }

    const data = await response.json();
    if (data['Error Message']) {
      throw new Error(data['Error Message']);
    }
    if (data['Note']) {
      throw new Error(data['Note']);
    }
    return data;
  }

  async getDailyData(symbol: string, outputSize: OutputSize = 'compact'): Promise<AlphaVantageDailyBar[]> {
    const cacheKey = `daily:${symbol}:${outputSize}`;
    const cached = this.getFromCache<AlphaVantageDailyBar[]>(cacheKey);
    if (cached) return cached;

    const data = await this.request({
      function: 'TIME_SERIES_DAILY',
      symbol,
      outputsize: outputSize,
      apikey: this.apiKey,
    });

    const series = data['Time Series (Daily)'];
    if (!series) {
      return [];
    }

    const parsed = Object.entries(series).map(([date, values]: any) => ({
      date,
      open: Number(values['1. open']),
      high: Number(values['2. high']),
      low: Number(values['3. low']),
      close: Number(values['4. close']),
      volume: Number(values['5. volume']),
    }));

    parsed.sort((a, b) => new Date(a.date).getTime() - new Date(b.date).getTime());

    this.setCache(cacheKey, parsed);
    return parsed;
  }

  async getQuote(symbol: string): Promise<AlphaVantageQuote | null> {
    const cacheKey = `quote:${symbol}`;
    const cached = this.getFromCache<AlphaVantageQuote>(cacheKey);
    if (cached) return cached;

    const data = await this.request({
      function: 'GLOBAL_QUOTE',
      symbol,
      apikey: this.apiKey,
    });

    const quote = data['Global Quote'];
    if (!quote) return null;

    const parsed = {
      symbol: quote['01. symbol'] || symbol,
      price: Number(quote['05. price']) || 0,
      change: Number(quote['09. change']) || 0,
      changePercent: parseFloat(String(quote['10. change percent'] || '0').replace('%', '')) || 0,
      timestamp: quote['07. latest trading day'],
    } as AlphaVantageQuote;

    this.setCache(cacheKey, parsed, 60 * 1000);
    return parsed;
  }

  async searchSymbols(query: string): Promise<AlphaVantageSearchResult[]> {
    const trimmed = query.trim();
    if (!trimmed) return [];

    const cacheKey = `search:${trimmed.toLowerCase()}`;
    const cached = this.getFromCache<AlphaVantageSearchResult[]>(cacheKey);
    if (cached) return cached;

    const data = await this.request({
      function: 'SYMBOL_SEARCH',
      keywords: trimmed,
      apikey: this.apiKey,
    });

    const matches = Array.isArray(data?.bestMatches) ? data.bestMatches : [];
    const parsed = matches.map((match: any) => ({
      symbol: match['1. symbol'] || '',
      name: match['2. name'] || '',
      type: match['3. type'] || '',
      region: match['4. region'] || '',
      currency: match['8. currency'] || '',
      matchScore: parseFloat(match['9. matchScore'] || '0') || 0,
    })).filter((item: AlphaVantageSearchResult) => item.symbol);

    this.setCache(cacheKey, parsed, 5 * 60 * 1000);
    return parsed;
  }
}

const alphaVantageClient = new AlphaVantageClient();

export default alphaVantageClient;
