import { addMonths, toParts } from '@/lib/date'

/*
 * The filters are kept in the address of the page (?year=2026&month=1), so they survive a refresh and the "back"
 * button. Without any of them, the list opens in the current month.
 */

export interface EntryFilters {
  /** Null shows the whole history. */
  year: number | null
  /** From 1 to 12. Null shows the whole year. */
  month: number | null
  typeId: number | null
  /** The first page is 0. */
  page: number
}

const WHOLE_HISTORY = 'all'
const LAST_YEAR = 9999

function readInteger(params: URLSearchParams, name: string, min: number, max: number) {
  const text = params.get(name) ?? ''
  const value = Number(text)
  return /^\d+$/.test(text) && value >= min && value <= max ? value : null
}

export function currentMonth(today: string): Pick<EntryFilters, 'year' | 'month'> {
  const { year, month } = toParts(today)
  return { year, month }
}

export function readFilters(params: URLSearchParams, today: string): EntryFilters {
  const typeId = readInteger(params, 'typeId', 1, Number.MAX_SAFE_INTEGER)
  const page = readInteger(params, 'page', 0, 1_000_000) ?? 0
  if (params.get('year') === WHOLE_HISTORY) {
    return { year: null, month: null, typeId, page }
  }
  const year = readInteger(params, 'year', 1, LAST_YEAR)
  const period =
    year === null ? currentMonth(today) : { year, month: readInteger(params, 'month', 1, 12) }
  return { ...period, typeId, page }
}

export function writeFilters({ year, month, typeId, page }: EntryFilters): URLSearchParams {
  const params = new URLSearchParams({ year: String(year ?? WHOLE_HISTORY) })
  if (year !== null && month !== null) {
    params.set('month', String(month))
  }
  if (typeId !== null) {
    params.set('typeId', String(typeId))
  }
  if (page > 0) {
    params.set('page', String(page))
  }
  return params
}

/** Moves the period one month back or forward, crossing the year when needed. */
export function shiftMonth(year: number, month: number, count: number) {
  const firstDay = `${String(year).padStart(4, '0')}-${String(month).padStart(2, '0')}-01`
  return currentMonth(addMonths(firstDay, count))
}
