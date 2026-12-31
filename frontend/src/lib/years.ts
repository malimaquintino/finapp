import { queryOptions } from '@tanstack/react-query'
import { api } from '@/lib/api'

/** Years with entries, plus the current one. Used by the year filters of the lists and of the report. */
export const yearsQuery = queryOptions({
  queryKey: ['report-years'],
  queryFn: () => api.get<number[]>('/reports/years'),
})
