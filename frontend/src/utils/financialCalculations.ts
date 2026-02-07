export interface BacktestResults {
  sharpeRatio: number;
  totalReturn: number;
  maxDrawdown: number;
  winRate: number;
  profitFactor: number;
  cagr: number;
  volatility: number;
}

export interface MonteCarloResults {
  expectedReturn: number;
  returnRange: [number, number];
  probabilityOfLoss: number;
  confidenceInterval: [number, number];
}

const clampNumber = (value: number) => (Number.isFinite(value) ? value : 0);

export const calculateDailyReturns = (prices: number[]): number[] => {
  if (!prices || prices.length < 2) return [];

  const returns: number[] = [];
  for (let i = 1; i < prices.length; i++) {
    const prev = prices[i - 1];
    const current = prices[i];
    if (!prev || !current) {
      returns.push(0);
      continue;
    }
    returns.push((current - prev) / prev);
  }
  return returns;
};

const mean = (values: number[]) => {
  if (!values.length) return 0;
  return values.reduce((sum, v) => sum + v, 0) / values.length;
};

const stdDev = (values: number[]) => {
  if (values.length < 2) return 0;
  const avg = mean(values);
  const variance = values.reduce((sum, v) => sum + Math.pow(v - avg, 2), 0) / (values.length - 1);
  return Math.sqrt(variance);
};

const percentile = (values: number[], p: number) => {
  if (!values.length) return 0;
  const sorted = [...values].sort((a, b) => a - b);
  const idx = (sorted.length - 1) * p;
  const lower = Math.floor(idx);
  const upper = Math.ceil(idx);
  if (lower === upper) return sorted[lower];
  const weight = idx - lower;
  return sorted[lower] * (1 - weight) + sorted[upper] * weight;
};

export const calculateBacktestMetrics = (prices: number[], initialCapital: number): BacktestResults => {
  const validPrices = prices.filter((p) => Number.isFinite(p) && p > 0);
  if (validPrices.length < 2) {
    return {
      sharpeRatio: 0,
      totalReturn: 0,
      maxDrawdown: 0,
      winRate: 0,
      profitFactor: 0,
      cagr: 0,
      volatility: 0,
    };
  }

  const returns = calculateDailyReturns(validPrices);
  const totalReturn = ((validPrices[validPrices.length - 1] / validPrices[0]) - 1) * 100;

  const avgReturn = mean(returns);
  const volatility = stdDev(returns) * Math.sqrt(252) * 100;
  const sharpeRatio = stdDev(returns) === 0 ? 0 : (avgReturn / stdDev(returns)) * Math.sqrt(252);

  let equity = initialCapital || 1;
  let peak = equity;
  let maxDrawdown = 0;

  returns.forEach((r) => {
    equity *= 1 + r;
    if (equity > peak) peak = equity;
    const drawdown = ((equity / peak) - 1) * 100;
    if (drawdown < maxDrawdown) maxDrawdown = drawdown;
  });

  const wins = returns.filter((r) => r > 0);
  const losses = returns.filter((r) => r < 0);
  const winRate = returns.length ? (wins.length / returns.length) * 100 : 0;

  const gainSum = wins.reduce((sum, r) => sum + r, 0);
  const lossSum = losses.reduce((sum, r) => sum + Math.abs(r), 0);
  const profitFactor = lossSum === 0 ? gainSum > 0 ? Infinity : 0 : gainSum / lossSum;

  const years = (validPrices.length - 1) / 252;
  const cagr = years > 0 ? (Math.pow(validPrices[validPrices.length - 1] / validPrices[0], 1 / years) - 1) * 100 : 0;

  return {
    sharpeRatio: clampNumber(sharpeRatio),
    totalReturn: clampNumber(totalReturn),
    maxDrawdown: clampNumber(maxDrawdown),
    winRate: clampNumber(winRate),
    profitFactor: clampNumber(profitFactor),
    cagr: clampNumber(cagr),
    volatility: clampNumber(volatility),
  };
};

export const monteCarloBoldsimulation = (
  returns: number[],
  iterations: number = 1000,
  horizon: number = 252
): MonteCarloResults => {
  if (!returns.length) {
    return {
      expectedReturn: 0,
      returnRange: [0, 0],
      probabilityOfLoss: 0,
      confidenceInterval: [0, 0],
    };
  }

  const simulatedReturns: number[] = [];
  for (let i = 0; i < iterations; i++) {
    let equity = 1;
    for (let d = 0; d < horizon; d++) {
      const r = returns[Math.floor(Math.random() * returns.length)] || 0;
      equity *= 1 + r;
    }
    simulatedReturns.push((equity - 1) * 100);
  }

  const expectedReturn = mean(simulatedReturns);
  const minReturn = Math.min(...simulatedReturns);
  const maxReturn = Math.max(...simulatedReturns);
  const probabilityOfLoss = simulatedReturns.filter((r) => r < 0).length / simulatedReturns.length;
  const confidenceInterval: [number, number] = [percentile(simulatedReturns, 0.05), percentile(simulatedReturns, 0.95)];

  return {
    expectedReturn: clampNumber(expectedReturn),
    returnRange: [clampNumber(minReturn), clampNumber(maxReturn)],
    probabilityOfLoss: clampNumber(probabilityOfLoss),
    confidenceInterval: [clampNumber(confidenceInterval[0]), clampNumber(confidenceInterval[1])],
  };
};
