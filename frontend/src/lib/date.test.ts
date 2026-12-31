import { describe, expect, it } from 'vitest'
import { addMonths, formatDate, today } from '@/lib/date'

describe('today', () => {
  it('should use the time zone of São Paulo', () => {
    // 01:30 in London is still 22:30 of the previous day in São Paulo
    expect(today(new Date('2027-01-01T01:30:00Z'))).toBe('2026-12-31')
    expect(today(new Date('2027-01-01T03:00:00Z'))).toBe('2027-01-01')
  })
})

describe('addMonths', () => {
  it.each([
    ['2026-01-10', 11, '2026-12-10'],
    ['2026-01-31', 1, '2026-02-28'],
    ['2028-01-31', 1, '2028-02-29'],
    ['2026-01-31', 2, '2026-03-31'],
    ['2026-12-31', 1, '2027-01-31'],
    ['2026-01-01', -1, '2025-12-01'],
    ['2026-11-15', 1, '2026-12-15'],
  ])('should move %s by %i months to %s', (date, count, expected) => {
    expect(addMonths(date, count)).toBe(expected)
  })
})

describe('formatDate', () => {
  it('should keep the day', () => {
    expect(formatDate('2026-01-01')).toBe('01/01/2026')
  })
})
