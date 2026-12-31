import { useMutation, useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'

export type IncomeNature = 'FIXED' | 'VARIABLE'

export const INCOME_NATURE_LABELS: Record<IncomeNature, string> = {
  FIXED: 'Fixo',
  VARIABLE: 'Variável',
}

export interface IncomeType {
  id: number
  name: string
  nature: IncomeNature | null
}

interface IncomeTypeInput {
  /** Without an id, a new one is created. */
  id?: number
  name: string
  nature: IncomeNature | null
}

const PATH = '/income-types'

export function useIncomeTypes() {
  return useQuery({
    queryKey: ['income-types'],
    queryFn: () => api.get<IncomeType[]>(PATH),
  })
}

export function useSaveIncomeType() {
  return useMutation({
    mutationFn: ({ id, ...body }: IncomeTypeInput) =>
      id === undefined ? api.post(PATH, body) : api.put(`${PATH}/${id}`, body),
  })
}
