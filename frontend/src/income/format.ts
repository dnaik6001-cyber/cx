export function formatMoney(amount: string, currencyCode: string) {
  const parts = amount.match(/^(-?)(\d+)(?:\.(\d+))?$/);
  if (!parts) {
    return `${currencyCode} ${amount}`;
  }

  const [, sign, integerPart, fractionPart = ''] = parts;
  const formatter = new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: currencyCode,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  });
  const integerFormatter = new Intl.NumberFormat('en-US', { maximumFractionDigits: 0 });
  const formattedParts = formatter.formatToParts(0);
  let integerRendered = false;

  return formattedParts.map((part) => {
    if (part.type === 'integer') {
      if (integerRendered) {
        return '';
      }
      integerRendered = true;
      const groupedInteger = integerFormatter.format(BigInt(integerPart));
      return sign ? `-${groupedInteger}` : groupedInteger;
    }
    if (part.type === 'fraction') {
      return fractionPart.padEnd(2, '0').slice(0, 2);
    }
    return part.value;
  }).join('');
}

export function amountForChart(amount: string) {
  const numeric = Number(amount);
  return Number.isFinite(numeric) ? numeric : 0;
}
