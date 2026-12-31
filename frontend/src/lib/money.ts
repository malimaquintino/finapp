const CURRENCY = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const DECIMAL = new Intl.NumberFormat('pt-BR', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

/** Digits with or without the thousands separator, and up to two decimal places after the comma. */
const AMOUNT_PATTERN = /^(\d{1,3}(\.\d{3})+|\d+)(,\d{1,2})?$/

/** From 1234.56 to "R$ 1.234,56". */
export function formatCurrency(amount: number): string {
  return CURRENCY.format(amount)
}

/** From 1234.56 to "1.234,56", as it is typed in a form. */
export function formatAmount(amount: number): string {
  return DECIMAL.format(amount)
}

/** The same limit as the database: 13 digits before the comma and 2 after. */
const MAX_DIGITS = 15

/**
 * Money mask, applied at each key: the digits come in from the cents, so "5" gives "0,05" and "5000" gives "50,00".
 * Without any digit other than zero, the field goes back to empty.
 */
export function maskAmount(text: string): string {
  const digits = text.replace(/\D/g, '').replace(/^0+/, '').slice(0, MAX_DIGITS)
  return digits === '' ? '' : formatAmount(Number(digits) / 100)
}

/**
 * Reads an amount typed in the Brazilian format, such as "1.215,50". Returns null when it is not valid. A text such
 * as "50.25" is rejected instead of guessed, since the dot is the thousands separator.
 */
export function parseAmount(text: string): number | null {
  const typed = text.replace('R$', '').trim()
  if (!AMOUNT_PATTERN.test(typed)) {
    return null
  }
  return Number(typed.replaceAll('.', '').replace(',', '.'))
}
