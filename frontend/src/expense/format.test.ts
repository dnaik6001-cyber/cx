import { describe, expect, it } from 'vitest';
import { formatMoney } from './format';

describe('expense formatMoney', () => {
  it('preserves cents and groups large totals', () => {
    expect(formatMoney('12345678901234567.89', 'INR'))
      .toBe('INR 12,345,678,901,234,567.89');
  });
});
