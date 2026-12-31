import { useEffect, useRef } from 'react'
import type { AnnualReport, MonthlyAmounts } from '@/features/report/api'
import { MONTH_NAMES, toParts, today } from '@/lib/date'
import { formatCurrency } from '@/lib/money'
import { cn } from '@/lib/utils'

type Period = 'past' | 'current' | 'future'

function periodOf(year: number, month: number): Period {
  const current = toParts(today())
  const difference = (year - current.year) * 12 + (month - current.month)
  if (difference === 0) {
    return 'current'
  }
  return difference < 0 ? 'past' : 'future'
}

interface ReportTableProps {
  report: AnnualReport
}

export function ReportTable({ report }: ReportTableProps) {
  const { year, rows, incomeTotals, expenseTotals, balance } = report
  const periods = MONTH_NAMES.map((_, index) => periodOf(year, index + 1))
  const hasEntries = [incomeTotals, expenseTotals].some(({ total }) => total !== 0)

  const scrollRef = useRef<HTMLDivElement>(null)
  const currentMonthRef = useRef<HTMLTableCellElement>(null)
  const totalRef = useRef<HTMLTableCellElement>(null)

  // When the table does not fit, opens with the current month beside the total, instead of in January. The report is
  // a dependency because its amounts change the width of the columns.
  useEffect(() => {
    const scroll = scrollRef.current
    const month = currentMonthRef.current
    const total = totalRef.current
    if (scroll && month && total) {
      scroll.scrollLeft =
        month.offsetLeft + month.offsetWidth + total.offsetWidth - scroll.clientWidth
    }
  }, [report])

  return (
    <>
      {!hasEntries && (
        <p className="mb-4 text-muted-foreground">Nenhum lançamento em {year}.</p>
      )}
      <div
        ref={scrollRef}
        role="region"
        aria-label={`Relatório de ${year}`}
        // Lets the keyboard scroll the table
        tabIndex={0}
        className="relative max-h-[calc(100dvh-12rem)] overflow-auto rounded-lg border bg-card outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
      >
        {/* Separate borders: collapsed ones do not follow the fixed cells */}
        <table className="w-full border-separate border-spacing-0 text-sm">
          <thead>
            <tr>
              <th
                scope="col"
                className="sticky top-0 left-0 z-20 border-r border-b bg-card px-3 py-3 text-left font-medium"
              >
                Tipo de gasto
              </th>
              {MONTH_NAMES.map((name, index) => (
                <th
                  key={name}
                  ref={periods[index] === 'current' ? currentMonthRef : undefined}
                  scope="col"
                  aria-current={periods[index] === 'current' ? 'date' : undefined}
                  className={cn(
                    'sticky top-0 z-10 border-b bg-card px-3 py-3 text-right font-medium',
                    periods[index] === 'current' && 'bg-primary text-primary-foreground',
                    periods[index] === 'future' && 'font-normal text-muted-foreground italic',
                  )}
                >
                  <abbr title={name} className="no-underline">
                    {name.slice(0, 3)}
                  </abbr>
                </th>
              ))}
              <th
                ref={totalRef}
                scope="col"
                className="sticky top-0 z-10 border-b border-l bg-card sm:right-0 sm:z-20 px-3 py-3 text-right font-semibold"
              >
                Total
              </th>
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => (
              <ReportRow key={row.typeId} label={row.typeName} amounts={row} periods={periods} />
            ))}
          </tbody>
          <tbody className="font-medium">
            <ReportRow label="Total de receitas" amounts={incomeTotals} periods={periods} isTotal />
            <ReportRow label="Total de gastos" amounts={expenseTotals} periods={periods} isTotal />
            <ReportRow label="Saldo" amounts={balance} periods={periods} isTotal isBalance />
          </tbody>
        </table>
      </div>
      <p className="mt-3 text-sm text-muted-foreground">
        {periods.includes('current') && 'O mês atual está em destaque. '}
        {periods.includes('future') && 'Os meses em itálico são previsão.'}
      </p>
    </>
  )
}

interface ReportRowProps {
  label: string
  amounts: MonthlyAmounts
  periods: Period[]
  isTotal?: boolean
  isBalance?: boolean
}

function ReportRow({
  label,
  amounts: { monthlyAmounts, total },
  periods,
  isTotal = false,
  isBalance = false,
}: ReportRowProps) {
  const background = isTotal ? 'bg-secondary' : 'bg-card'
  const cell = cn('border-b px-3 py-2.5', background, isBalance && 'font-semibold')

  /** Zero is dimmed, so that the months with entries stand out. The balance has color besides the sign. */
  function colorOf(amount: number) {
    if (amount === 0) {
      return 'text-muted-foreground'
    }
    if (!isBalance) {
      return undefined
    }
    return amount < 0 ? 'text-destructive' : 'text-positive'
  }

  return (
    <tr>
      <th
        scope="row"
        className={cn(
          cell,
          'sticky left-0 z-10 max-w-32 min-w-28 border-r text-left break-words sm:max-w-56 sm:min-w-44',
          !isTotal && 'font-normal',
        )}
      >
        {label}
      </th>
      {monthlyAmounts.map((amount, index) => (
        <td
          key={MONTH_NAMES[index]}
          className={cn(
            cell,
            'text-right whitespace-nowrap tabular-nums',
            periods[index] === 'current' && 'bg-accent',
            periods[index] === 'future' && 'italic',
            colorOf(amount),
          )}
        >
          {formatCurrency(amount)}
        </td>
      ))}
      <td
        className={cn(
          cell,
          'border-l text-right font-semibold whitespace-nowrap tabular-nums sm:sticky sm:right-0',
          colorOf(total),
        )}
      >
        {formatCurrency(total)}
      </td>
    </tr>
  )
}
