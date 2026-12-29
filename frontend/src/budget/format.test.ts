import { describe, expect, it } from 'vitest';
import { formatAmount } from './format';

describe('budget formatAmount', () => {
  it('formats exact decimal currency totals', () => {
    expect(formatAmount('12345678901234567.89', 'INR'))
      .toBe('INR 12,345,678,901,234,567.89');
  });
});
