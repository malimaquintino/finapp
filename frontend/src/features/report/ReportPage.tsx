import { useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { QueryState } from '@/components/QueryState'
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select'
import { useAnnualReport } from '@/features/report/api'
import { ReportTable } from '@/features/report/ReportTable'
import { toParts, today } from '@/lib/date'
import { yearsQuery } from '@/lib/years'

export function ReportPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const currentYear = toParts(today()).year
  const yearParam = searchParams.get('year') ?? ''
  const year = /^[1-9]\d{0,3}$/.test(yearParam) ? Number(yearParam) : currentYear

  const { data: savedYears = [] } = useQuery(yearsQuery)
  const years = [...new Set([...savedYears, currentYear, year])].sort((a, b) => b - a)
  const query = useAnnualReport(year)

  return (
    <>
      <PageHeader
        title="Relatório anual"
        description="Quanto você gastou por tipo em cada mês, e quanto sobrou."
        action={
          <div className="w-28">
            <NativeSelect
              aria-label="Ano"
              value={year}
              onChange={({ target }) => setSearchParams({ year: target.value })}
            >
              {years.map((option) => (
                <NativeSelectOption key={option} value={option}>
                  {option}
                </NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
        }
      />
      <QueryState query={query}>{(report) => <ReportTable report={report} />}</QueryState>
    </>
  )
}
