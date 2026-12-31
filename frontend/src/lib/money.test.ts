import { describe, expect, it } from 'vitest'
import { formatAmount, formatCurrency, maskAmount, parseAmount } from '@/lib/money'

describe('parseAmount', () => {
  it.each([
    ['1.215,50', 1215.5],
    ['1215,50', 1215.5],
    ['1215,5', 1215.5],
    ['1.215', 1215],
    ['50', 50],
    ['0,01', 0.01],
    [' R$ 1.234.567,89 ', 1234567.89],
    ['9999999999999,99', 9999999999999.99],
  ])('should read "%s"', (text, amount) => {
    expect(parseAmount(text)).toBe(amount)
  })

  it.each(['', 'abc', '50.25', '1.21', '1,234.56', '10,123', '-5', '1.2.3', '1e3'])(
    'should reject "%s"',
    (text) => {
      expect(parseAmount(text)).toBeNull()
    },
  )

  it('should read back what formatAmount writes', () => {
    expect(formatAmount(1215.5)).toBe('1.215,50')
    expect(parseAmount(formatAmount(1215.5))).toBe(1215.5)
  })
})

describe('maskAmount', () => {
  it.each([
    ['5', '0,05'],
    ['0,050', '0,50'],
    ['5000', '50,00'],
    ['1.215,50', '1.215,50'],
    ['1.215,5', '121,55'],
    ['R$ 50,00abc', '50,00'],
    ['0,0', ''],
    ['', ''],
    ['99999999999999999', '9.999.999.999.999,99'],
  ])('should turn "%s" into "%s"', (typed, masked) => {
    expect(maskAmount(typed)).toBe(masked)
  })
})

describe('formatCurrency', () => {
  it('should use the Brazilian format', () => {
    // Intl puts a non-breaking space after R$
    expect(formatCurrency(1234.56)).toBe('R$\u00a01.234,56')
    expect(formatCurrency(-100)).toBe('-R$\u00a0100,00')
  })
})
