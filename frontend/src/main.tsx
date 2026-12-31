import { QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { createBrowserRouter, RouterProvider } from 'react-router'
import { Toaster } from '@/components/Toaster'
import { createQueryClient } from '@/lib/queryClient'
import { routes } from '@/routes/routes'
import './index.css'

const queryClient = createQueryClient()
const router = createBrowserRouter(routes)

const root = document.getElementById('root')
if (!root) {
  throw new Error('index.html must have an element with id "root"')
}

createRoot(root).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
      <Toaster />
    </QueryClientProvider>
  </StrictMode>,
)
