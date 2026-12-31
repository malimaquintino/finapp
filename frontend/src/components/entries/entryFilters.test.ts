import { describe, expect, it } from 'vitest'
import { readFilters, shiftMonth, writeFilters } from '@/components/entries/entryFilters'

const TODAY = '2026-12-30'
const read = (query: string) => readFilters(new URLSearchParams(query), TODAY)

describe('entry filters', () => {
  it('should open in the current month', () => {
    expect(read('')).toEqual({ year: 2026, month: 12, typeId: null, page: 0 })
  })

  it('should show the whole year when only the year is given', () => {
    expect(read('year=2025')).toEqual({ year: 2025, month: null, typeId: null, page: 0 })
  })

  it('should ignore the month in the whole history', () => {
    expect(read('year=all&month=3&typeId=4')).toEqual({ year: null, month: null, typeId: 4, page: 0 })
  })

  it('should ignore invalid values', () => {
    expect(read('year=abc&month=13&typeId=-1&page=1.5')).toEqual(read(''))
  })

  it.each([
    { year: 2026, month: 1, typeId: 4, page: 2 },
    { year: 2026, month: null, typeId: null, page: 0 },
    { year: null, month: null, typeId: 4, page: 1 },
  ])('should read back what was written: %o', (filters) => {
    expect(readFilters(writeFilters(filters), TODAY)).toEqual(filters)
  })

  it('should cross the year when moving the month', () => {
    expect(shiftMonth(2026, 12, 1)).toEqual({ year: 2027, month: 1 })
    expect(shiftMonth(2026, 1, -1)).toEqual({ year: 2025, month: 12 })
  })
})
