import { useMutation, useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'

export interface ExpenseClassification {
  id: number
  name: string
}

interface ExpenseClassificationInput {
  /** Without an id, a new one is created. */
  id?: number
  name: string
}

const PATH = '/expense-classifications'

export function useExpenseClassifications() {
  return useQuery({
    queryKey: ['expense-classifications'],
    queryFn: () => api.get<ExpenseClassification[]>(PATH),
  })
}

export function useSaveExpenseClassification() {
  return useMutation({
    mutationFn: ({ id, ...body }: ExpenseClassificationInput) =>
      id === undefined
        ? api.post<ExpenseClassification>(PATH, body)
        : api.put<ExpenseClassification>(`${PATH}/${id}`, body),
  })
}
