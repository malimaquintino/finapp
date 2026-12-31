import { describe, expect, it, vi } from 'vitest'
import { api } from '@/lib/api'
import { fakeBackend, json } from '@/test/fakeBackend'

describe('api', () => {
  it('should leave out the parameters without a value', async () => {
    const requests = fakeBackend({ 'GET /api/expenses': () => json([]) })

    await api.get('/expenses', { year: 2026, month: null, page: 0 })

    expect(requests[0].url).toBe('/api/expenses?year=2026&page=0')
  })

  it('should read the message and the fields of a ProblemDetail', async () => {
    const errors = [{ field: 'amount', message: 'deve ser maior que 0' }]
    fakeBackend({
      'POST /api/expenses': () => json({ detail: 'Há campos inválidos.', errors }, 400),
    })

    await expect(api.post('/expenses', {})).rejects.toMatchObject({
      message: 'Há campos inválidos.',
      status: 400,
      fieldErrors: errors,
    })
  })

  it('should accept an answer without a body', async () => {
    fakeBackend({ 'DELETE /api/expenses/1': () => new Response(null, { status: 204 }) })

    await expect(api.delete('/expenses/1')).resolves.toBeUndefined()
  })

  it('should explain that the backend is off when the proxy answers in its place', async () => {
    fakeBackend({ 'GET /api/expenses': () => new Response('', { status: 502 }) })

    await expect(api.get('/expenses')).rejects.toMatchObject({
      message: expect.stringContaining('Verifique se o backend está no ar'),
      status: null,
    })
  })

  it('should explain that the server is unreachable when there is no answer', async () => {
    vi.stubGlobal('fetch', () => Promise.reject(new TypeError('Failed to fetch')))

    await expect(api.get('/expenses')).rejects.toMatchObject({
      message: expect.stringContaining('Não foi possível falar com o servidor'),
      status: null,
    })
  })
})
