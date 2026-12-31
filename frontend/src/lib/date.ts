/*
 * Dates are always text in the format yyyy-mm-dd, the same one used by the API. They are never converted with
 * new Date('yyyy-mm-dd'), because the time zone could change the day.
 */

const TIME_ZONE = 'America/Sao_Paulo'

export const MIN_YEAR = 2000
export const MAX_YEAR = 2100

export const MONTH_NAMES = [
  'Janeiro',
  'Fevereiro',
  'Março',
  'Abril',
  'Maio',
  'Junho',
  'Julho',
  'Agosto',
  'Setembro',
  'Outubro',
  'Novembro',
  'Dezembro',
]

export interface DateParts {
  year: number
  /** From 1 to 12. */
  month: number
  day: number
}

export function toParts(isoDate: string): DateParts {
  const [year, month, day] = isoDate.split('-').map(Number)
  return { year, month, day }
}

function toIsoDate({ year, month, day }: DateParts): string {
  return [
    String(year).padStart(4, '0'),
    String(month).padStart(2, '0'),
    String(day).padStart(2, '0'),
  ].join('-')
}

/** Today in São Paulo, the same rule as the backend. */
export function today(now: Date = new Date()): string {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone: TIME_ZONE,
    year: 'numeric',
    month: 'numeric',
    day: 'numeric',
  }).formatToParts(now)
  const read = (type: string) => Number(parts.find((part) => part.type === type)?.value)
  return toIsoDate({ year: read('year'), month: read('month'), day: read('day') })
}

/** Moves a date by whole months. A day that does not exist becomes the last one: 31/01 gives 28/02. */
export function addMonths(isoDate: string, count: number): string {
  const { year, month, day } = toParts(isoDate)
  const monthIndex = year * 12 + (month - 1) + count
  const newYear = Math.floor(monthIndex / 12)
  const newMonth = (monthIndex % 12) + 1
  const lastDay = new Date(Date.UTC(newYear, newMonth, 0)).getUTCDate()
  return toIsoDate({ year: newYear, month: newMonth, day: Math.min(day, lastDay) })
}

/** From 2026-01-10 to 10/01/2026. */
export function formatDate(isoDate: string): string {
  return isoDate.split('-').reverse().join('/')
}
