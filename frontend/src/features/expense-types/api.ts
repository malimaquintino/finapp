import { useMutation, useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'

export interface ExpenseType {
  id: number
  name: string
  classificationId: number | null
  classificationName: string | null
}

interface ExpenseTypeInput {
  /** Without an id, a new one is created. */
  id?: number
  name: string
  classificationId: number | null
}

const PATH = '/expense-types'

export function useExpenseTypes() {
  return useQuery({
    queryKey: ['expense-types'],
    queryFn: () => api.get<ExpenseType[]>(PATH),
  })
}

export function useSaveExpenseType() {
  return useMutation({
    mutationFn: ({ id, ...body }: ExpenseTypeInput) =>
      id === undefined ? api.post(PATH, body) : api.put(`${PATH}/${id}`, body),
  })
}
