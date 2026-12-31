import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'

export interface MonthlyAmounts {
  /** Always twelve amounts, from January to December. */
  monthlyAmounts: number[]
  total: number
}

export interface AnnualReportRow extends MonthlyAmounts {
  typeId: number
  typeName: string
}

export interface AnnualReport {
  year: number
  rows: AnnualReportRow[]
  incomeTotals: MonthlyAmounts
  expenseTotals: MonthlyAmounts
  balance: MonthlyAmounts
}

export function useAnnualReport(year: number) {
  return useQuery({
    queryKey: ['annual-report', year],
    queryFn: () => api.get<AnnualReport>('/reports/annual', { year }),
    // Keeps the current table on the screen while the other year is loading
    placeholderData: keepPreviousData,
  })
}
