export function formatMoney(amount: string, currencyCode: string): string {
  const normalized = amount.trim();
  const negative = normalized.startsWith('-');
  const unsigned = negative ? normalized.slice(1) : normalized;
  const [whole = '0', fraction = ''] = unsigned.split('.');
  const exactWhole = whole.replace(/^0+(?=\d)/, '') || '0';
  const grouped = exactWhole.replace(/\B(?=(\d{3})+(?!\d))/g, ',');
  const cents = fraction.padEnd(2, '0').slice(0, 2);
  return `${negative ? '-' : ''}${currencyCode} ${grouped}.${cents}`;
}

export function amountForChart(amount: string): number {
  const [whole = '0', fraction = ''] = amount.split('.');
  const value = Number(`${whole}.${fraction.padEnd(2, '0').slice(0, 2)}`);
  return Number.isFinite(value) ? value : 0;
}
