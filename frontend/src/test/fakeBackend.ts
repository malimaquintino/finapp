import { vi } from 'vitest'

interface FakeRequest {
  method: string
  /** Address with the query string, such as /api/expenses?year=2026. */
  url: string
  body: unknown
}

type Handler = (request: FakeRequest) => Response

export function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': status < 400 ? 'application/json' : 'application/problem+json' },
  })
}

/**
 * Replaces the backend. The handlers are found by method and path, such as "GET /api/expenses". Returns the requests
 * received, in order.
 */
export function fakeBackend(handlers: Record<string, Handler>): FakeRequest[] {
  const requests: FakeRequest[] = []
  vi.stubGlobal('fetch', (url: string, init: RequestInit) => {
    const request: FakeRequest = {
      method: init.method ?? 'GET',
      url,
      body: typeof init.body === 'string' ? JSON.parse(init.body) : undefined,
    }
    requests.push(request)
    const key = `${request.method} ${url.split('?')[0]}`
    const handler = handlers[key]
    return handler
      ? Promise.resolve(handler(request))
      : Promise.reject(new Error(`No handler for ${key}`))
  })
  return requests
}
