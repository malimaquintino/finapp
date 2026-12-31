import { keepPreviousData, useMutation, useQuery } from '@tanstack/react-query'
import type { EntryFilters } from '@/components/entries/entryFilters'
import { api } from '@/lib/api'

/** An entry is an expense or an income: both have the same fields and rules, and only the address changes. */
export type EntryResource = 'expenses' | 'incomes'

export interface EntryValues {
  typeId: number
  amount: number
  /** Format yyyy-mm-dd. */
  entryDate: string
  description: string | null
}

export interface Entry extends EntryValues {
  id: number
  typeName: string
}

export interface EntryCreation extends EntryValues {
  /** Total of monthly entries, counting the first one. Without it, only one is created. */
  recurrenceCount?: number
}

export interface EntryPage {
  items: Entry[]
  page: number
  size: number
  totalItems: number
  totalPages: number
}

export function useEntries(resource: EntryResource, filters: EntryFilters) {
  return useQuery({
    queryKey: [resource, filters],
    queryFn: () => api.get<EntryPage>(`/${resource}`, { ...filters }),
    // Keeps the current list on the screen while the next one is loading
    placeholderData: keepPreviousData,
  })
}

export function useCreateEntry(resource: EntryResource) {
  return useMutation({
    mutationFn: (creation: EntryCreation) => api.post<unknown[]>(`/${resource}`, creation),
  })
}

export function useUpdateEntry(resource: EntryResource) {
  return useMutation({
    // The API replaces the whole entry, so every field is sent, even the ones that did not change
    mutationFn: ({ id, typeId, amount, entryDate, description }: EntryValues & { id: number }) =>
      api.put(`/${resource}/${id}`, { typeId, amount, entryDate, description }),
  })
}

export function useDeleteEntry(resource: EntryResource) {
  return useMutation({
    mutationFn: (id: number) => api.delete(`/${resource}/${id}`),
  })
}
