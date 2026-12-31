import { MutationCache, QueryClient } from '@tanstack/react-query'
import { ApiError } from '@/lib/api'

const MAX_RETRIES = 1

export function createQueryClient(): QueryClient {
  const queryClient: QueryClient = new QueryClient({
    // Any saved change refreshes the data on the screen. Names and totals appear in several screens, so everything is
    // refreshed: it is simpler than listing what each change affects.
    mutationCache: new MutationCache({
      onSuccess: () => queryClient.invalidateQueries(),
    }),
    defaultOptions: {
      queries: {
        // The backend is on this machine, so the application must work without internet
        networkMode: 'always',
        // Trying again only helps when the backend did not answer
        retry: (failures, error) =>
          failures < MAX_RETRIES && error instanceof ApiError && error.status === null,
      },
      mutations: { networkMode: 'always' },
    },
  })
  return queryClient
}
