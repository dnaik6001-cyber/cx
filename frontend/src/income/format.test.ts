import { describe, expect, it } from 'vitest';
import { formatMoney } from './format';

describe('formatMoney', () => {
  it('formats large decimal money without losing cents to floating point rounding', () => {
    expect(formatMoney('12345678901234567.89', 'INR'))
      .toContain('12,345,678,901,234,567.89');
  });
});
