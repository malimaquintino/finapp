import { useQuery } from '@tanstack/react-query'
import { ChevronLeftIcon, ChevronRightIcon } from 'lucide-react'
import {
  currentMonth,
  type EntryFilters,
  shiftMonth,
} from '@/components/entries/entryFilters'
import type { EntryTypeOption } from '@/components/entries/EntryForm'
import { Button } from '@/components/ui/button'
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select'
import { MONTH_NAMES, today } from '@/lib/date'
import { yearsQuery } from '@/lib/years'

interface EntryFilterBarProps {
  filters: EntryFilters
  types: EntryTypeOption[]
  onChange: (filters: EntryFilters) => void
}

export function EntryFilterBar({ filters, types, onChange }: EntryFilterBarProps) {
  const { year, month, typeId } = filters
  const { data: savedYears = [] } = useQuery(yearsQuery)
  const current = currentMonth(today())
  const years = [...new Set([...savedYears, current.year, year])]
    .filter((option) => option !== null)
    .sort((a, b) => b - a)
  const isCurrentMonth = year === current.year && month === current.month

  /** Any change goes back to the first page. */
  function change(changes: Partial<EntryFilters>) {
    onChange({ ...filters, ...changes, page: 0 })
  }

  /** Only makes sense when a single month is on the screen. */
  function monthButton(count: number) {
    if (year === null || month === null) {
      return null
    }
    const label = count < 0 ? 'Mês anterior' : 'Próximo mês'
    const Icon = count < 0 ? ChevronLeftIcon : ChevronRightIcon
    return (
      <Button
        variant="outline"
        size="icon"
        aria-label={label}
        title={label}
        onClick={() => change(shiftMonth(year, month, count))}
      >
        <Icon />
      </Button>
    )
  }

  return (
    <div className="mb-4 flex flex-wrap items-center gap-3">
      <div className="flex w-full items-center gap-2 sm:w-auto">
        {monthButton(-1)}
        <div className="flex-1 sm:w-44 sm:flex-none">
          <NativeSelect
            aria-label="Mês"
            value={month ?? ''}
            disabled={year === null}
            onChange={({ target }) => change({ month: Number(target.value) || null })}
          >
            <NativeSelectOption value="">Todos os meses</NativeSelectOption>
            {MONTH_NAMES.map((name, index) => (
              <NativeSelectOption key={name} value={index + 1}>
                {name}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        </div>
        <div className="flex-1 sm:w-40 sm:flex-none">
          <NativeSelect
            aria-label="Ano"
            value={year ?? ''}
            onChange={({ target }) =>
              change(
                target.value === ''
                  ? { year: null, month: null }
                  : { year: Number(target.value) },
              )
            }
          >
            <NativeSelectOption value="">Todos os anos</NativeSelectOption>
            {years.map((option) => (
              <NativeSelectOption key={option} value={option}>
                {option}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        </div>
        {monthButton(1)}
      </div>
      <div className="w-full sm:w-56">
        <NativeSelect
          aria-label="Tipo"
          value={typeId ?? ''}
          onChange={({ target }) => change({ typeId: Number(target.value) || null })}
        >
          <NativeSelectOption value="">Todos os tipos</NativeSelectOption>
          {types.map(({ id, name }) => (
            <NativeSelectOption key={id} value={id}>
              {name}
            </NativeSelectOption>
          ))}
        </NativeSelect>
      </div>
      {!isCurrentMonth && (
        <Button variant="ghost" onClick={() => change(current)}>
          Voltar ao mês atual
        </Button>
      )}
      {year !== null && (
        <Button variant="ghost" onClick={() => change({ year: null, month: null })}>
          Ver todo o histórico
        </Button>
      )}
    </div>
  )
}
