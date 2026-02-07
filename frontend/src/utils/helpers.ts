import { format, formatDistance, parseISO } from 'date-fns';

/**
 * Format currency with proper symbols
 */
export function formatCurrency(value: number, currency: string = 'USD'): string {
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(value);
}

/**
 * Format percentage with sign
 */
export function formatPercent(value: number, decimals: number = 2): string {
  const sign = value >= 0 ? '+' : '';
  return `${sign}${value.toFixed(decimals)}%`;
}

/**
 * Format large numbers with abbreviations
 */
export function formatCompactNumber(value: number): string {
  if (Math.abs(value) >= 1e9) {
    return `${(value / 1e9).toFixed(2)}B`;
  }
  if (Math.abs(value) >= 1e6) {
    return `${(value / 1e6).toFixed(2)}M`;
  }
  if (Math.abs(value) >= 1e3) {
    return `${(value / 1e3).toFixed(2)}K`;
  }
  return value.toFixed(2);
}

/**
 * Format timestamp to readable date
 */
export function formatDate(dateString: string, formatString: string = 'MMM dd, yyyy'): string {
  try {
    return format(parseISO(dateString), formatString);
  } catch (error) {
    return dateString;
  }
}

/**
 * Format timestamp to time only
 */
export function formatTime(dateString: string): string {
  try {
    return format(parseISO(dateString), 'HH:mm:ss');
  } catch (error) {
    return dateString;
  }
}

/**
 * Format relative time (2h ago, 3 days ago)
 */
export function formatRelativeTime(dateString: string): string {
  try {
    return formatDistance(parseISO(dateString), new Date(), { addSuffix: true });
  } catch (error) {
    return dateString;
  }
}

/**
 * Get risk level from score
 */
export function getRiskLevel(score: number): 'LOW' | 'MEDIUM' | 'HIGH' {
  if (score <= 33) return 'LOW';
  if (score <= 66) return 'MEDIUM';
  return 'HIGH';
}

/**
 * Get color class for PnL value
 */
export function getPnLColorClass(value: number): string {
  if (value > 0) return 'text-green-500';
  if (value < 0) return 'text-red-500';
  return 'text-gray-500';
}

/**
 * Truncate text with ellipsis
 */
export function truncate(text: string, maxLength: number): string {
  if (text.length <= maxLength) return text;
  return text.substring(0, maxLength - 3) + '...';
}

/**
 * Debounce function
 */
export function debounce<T extends (...args: any[]) => any>(
  func: T,
  delay: number
): (...args: Parameters<T>) => void {
  let timeoutId: ReturnType<typeof setTimeout>;
  return (...args: Parameters<T>) => {
    clearTimeout(timeoutId);
    timeoutId = setTimeout(() => func(...args), delay);
  };
}

/**
 * Generate random ID
 */
export function generateId(): string {
  return Math.random().toString(36).substring(2, 11);
}

/**
 * Class name helper (like clsx)
 */
export function cn(...classes: (string | undefined | null | false)[]): string {
  return classes.filter(Boolean).join(' ');
}

/**
 * Calculate relevance stars from score (0-100 -> 0-5 stars)
 */
export function getRelevanceStars(score: number): { full: number; empty: number } {
  const stars = Math.round((score / 100) * 5);
  return { full: stars, empty: 5 - stars };
}

/**
 * Parse sentiment color
 */
export function getSentimentColor(sentiment: string | null): string {
  switch (sentiment) {
    case 'Bullish':
      return '#10b981';
    case 'Bearish':
      return '#ef4444';
    default:
      return '#6b7280';
  }
}

/**
 * Format symbol tags for display
 */
export function formatSymbolTag(symbol: string): string {
  return symbol.toUpperCase();
}
