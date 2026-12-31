import { fireEvent, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { Entry, EntryPage } from '@/components/entries/entryApi'
import { fakeBackend, json } from '@/test/fakeBackend'
import { renderApp } from '@/test/renderApp'

const WATER: Entry = {
  id: 7,
  typeId: 4,
  typeName: 'Água',
  amount: 50,
  entryDate: '2026-01-10',
  description: 'Estimativa',
}

function pageOf(items: Entry[], changes: Partial<EntryPage> = {}): EntryPage {
  return { items, page: 0, size: 20, totalItems: items.length, totalPages: 1, ...changes }
}

// Expenses and incomes must behave the same way, so every test runs for both screens
describe.each([
  { resource: 'expenses', types: 'expense-types', newLabel: 'Novo gasto' },
  { resource: 'incomes', types: 'income-types', newLabel: 'Nova receita' },
])('EntriesPage of $resource', ({ resource, types, newLabel }) => {
  const path = `/api/${resource}`

  function startBackend(page: EntryPage = pageOf([WATER])) {
    return fakeBackend({
      [`GET /api/${types}`]: () => json([{ id: 4, name: 'Água' }]),
      'GET /api/reports/years': () => json([2026]),
      [`GET ${path}`]: () => json(page),
      [`POST ${path}`]: ({ body }) => {
        const { recurrenceCount = 1 } = body as { recurrenceCount?: number }
        return json(Array(recurrenceCount).fill({}), 201)
      },
      [`PUT ${path}/7`]: () => json({}),
      [`DELETE ${path}/7`]: () => new Response(null, { status: 204 }),
    })
  }

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date('2026-01-10T12:00:00-03:00') })
  })

  it('should open in the current month', async () => {
    const requests = startBackend()
    renderApp(`/${resource}`)

    await screen.findByText('Estimativa')
    expect(screen.getByLabelText('Mês')).toHaveDisplayValue('Janeiro')
    expect(requests.map(({ url }) => url)).toContain(`${path}?year=2026&month=1&page=0`)
  })

  it('should show the whole history', async () => {
    const requests = startBackend()
    renderApp(`/${resource}`)

    await userEvent.click(await screen.findByRole('button', { name: 'Ver todo o histórico' }))

    await waitFor(() => expect(requests.map(({ url }) => url)).toContain(`${path}?page=0`))
    expect(screen.getByLabelText('Ano')).toHaveDisplayValue('Todos os anos')
  })

  it('should highlight only future entries', async () => {
    startBackend(pageOf([{ ...WATER, id: 8, entryDate: '2026-01-11' }, WATER]))
    renderApp(`/${resource}`)

    await screen.findAllByText('Estimativa')
    const [, future, current] = screen.getAllByRole('row')
    expect(within(future).getAllByText('Futuro').length).toBeGreaterThan(0)
    expect(within(current).queryByText('Futuro')).not.toBeInTheDocument()
  })

  it('should create one entry today, reading the Brazilian amount', async () => {
    const requests = startBackend()
    renderApp(`/${resource}`)

    await userEvent.click(await screen.findByRole('button', { name: newLabel }))
    const dialog = within(screen.getByRole('dialog'))
    expect(dialog.getByLabelText('Data')).toHaveValue('2026-01-10')
    await userEvent.type(dialog.getByLabelText('Tipo'), 'agua{Enter}')
    await userEvent.type(dialog.getByLabelText('Valor (R$)'), '1.215,50')
    await userEvent.click(dialog.getByRole('button', { name: 'Salvar' }))

    expect(await screen.findByText(/em 10\/01\/2026\./)).toBeInTheDocument()
    expect(requests.find(({ method }) => method === 'POST')?.body).toEqual({
      typeId: 4,
      amount: 1215.5,
      entryDate: '2026-01-10',
      description: null,
    })
  })

  it('should create recurring entries and show their period', async () => {
    const requests = startBackend()
    renderApp(`/${resource}`)

    await userEvent.click(await screen.findByRole('button', { name: newLabel }))
    const dialog = within(screen.getByRole('dialog'))
    expect(dialog.queryByLabelText('Quantas vezes')).not.toBeInTheDocument()
    await userEvent.click(dialog.getByLabelText('Repetir todo mês'))
    expect(
      dialog.getByText('12 lançamentos, de 10/01/2026 a 10/12/2026'),
    ).toBeInTheDocument()

    await userEvent.type(dialog.getByLabelText('Tipo'), 'agua{Enter}')
    await userEvent.type(dialog.getByLabelText('Valor (R$)'), '5000')
    await userEvent.clear(dialog.getByLabelText('Quantas vezes'))
    await userEvent.type(dialog.getByLabelText('Quantas vezes'), '3')
    await userEvent.click(dialog.getByRole('button', { name: 'Salvar' }))

    expect(await screen.findByText(/^3 .*por mês\.$/)).toBeInTheDocument()
    expect(requests.find(({ method }) => method === 'POST')?.body).toMatchObject({
      recurrenceCount: 3,
    })
  })

  it.each(['1', '61', '2.5'])('should reject repeating %s times', async (count) => {
    const requests = startBackend()
    renderApp(`/${resource}`)

    await userEvent.click(await screen.findByRole('button', { name: newLabel }))
    const dialog = within(screen.getByRole('dialog'))
    await userEvent.click(dialog.getByLabelText('Repetir todo mês'))
    fireEvent.change(dialog.getByLabelText('Quantas vezes'), { target: { value: count } })
    await userEvent.click(dialog.getByRole('button', { name: 'Salvar' }))

    expect(await dialog.findByText('Informe de 2 a 60 vezes.')).toBeInTheDocument()
    expect(dialog.getByText('Escolha o tipo.')).toBeInTheDocument()
    expect(dialog.getByText('Informe o valor.')).toBeInTheDocument()
    expect(requests.some(({ method }) => method === 'POST')).toBe(false)
  })

  it('should forget an invalid count when the entry stops being recurring', async () => {
    const requests = startBackend()
    renderApp(`/${resource}`)

    await userEvent.click(await screen.findByRole('button', { name: newLabel }))
    const dialog = within(screen.getByRole('dialog'))
    await userEvent.type(dialog.getByLabelText('Tipo'), 'agua{Enter}')
    await userEvent.type(dialog.getByLabelText('Valor (R$)'), '5000')
    await userEvent.click(dialog.getByLabelText('Repetir todo mês'))
    await userEvent.clear(dialog.getByLabelText('Quantas vezes'))
    await userEvent.click(dialog.getByLabelText('Repetir todo mês'))
    await userEvent.click(dialog.getByRole('button', { name: 'Salvar' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(requests.find(({ method }) => method === 'POST')?.body).not.toHaveProperty(
      'recurrenceCount',
    )
  })

  it('should show the field errors of the backend next to the field', async () => {
    startBackend()
    const errors = [{ field: 'amount', message: 'deve ser maior que 0' }]
    fakeBackend({
      [`GET /api/${types}`]: () => json([{ id: 4, name: 'Água' }]),
      'GET /api/reports/years': () => json([2026]),
      [`GET ${path}`]: () => json(pageOf([WATER])),
      [`PUT ${path}/7`]: () => json({ detail: 'Há campos inválidos.', errors }, 400),
    })
    renderApp(`/${resource}`)

    await userEvent.click(await screen.findByRole('button', { name: /^Editar Água/ }))
    const dialog = within(screen.getByRole('dialog'))
    await userEvent.click(dialog.getByRole('button', { name: 'Salvar' }))

    await dialog.findByText('deve ser maior que 0')
    expect(dialog.getByLabelText('Valor (R$)')).toHaveAccessibleDescription('deve ser maior que 0')
  })

  it('should edit without changing the date and without offering recurrence', async () => {
    const requests = startBackend()
    renderApp(`/${resource}`)

    await userEvent.click(await screen.findByRole('button', { name: /^Editar Água/ }))
    const dialog = within(screen.getByRole('dialog'))
    expect(dialog.queryByLabelText('Repetir todo mês')).not.toBeInTheDocument()
    await userEvent.clear(dialog.getByLabelText(/Descrição/))
    await userEvent.click(dialog.getByRole('button', { name: 'Salvar' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(requests.find(({ method }) => method === 'PUT')?.body).toEqual({
      typeId: 4,
      amount: 50,
      entryDate: '2026-01-10',
      description: null,
    })
  })

  it('should change only the amount in the list', async () => {
    const requests = startBackend()
    renderApp(`/${resource}`)

    await userEvent.click(await screen.findByRole('button', { name: /^Mudar o valor/ }))
    const input = screen.getByLabelText('Novo valor')
    expect(input).toHaveValue('50,00')
    await userEvent.clear(input)
    await userEvent.type(input, '55,94{Enter}')

    expect(await screen.findByText('Valor atualizado.')).toBeInTheDocument()
    expect(requests.find(({ method }) => method === 'PUT')?.body).toEqual({
      typeId: 4,
      amount: 55.94,
      entryDate: '2026-01-10',
      description: 'Estimativa',
    })
  })

  it('should reject zero and cancel with Esc', async () => {
    const requests = startBackend()
    renderApp(`/${resource}`)

    await userEvent.click(await screen.findByRole('button', { name: /^Mudar o valor/ }))
    await userEvent.clear(screen.getByLabelText('Novo valor'))
    await userEvent.type(screen.getByLabelText('Novo valor'), '0{Enter}')
    expect(await screen.findByText('Informe o valor.')).toBeInTheDocument()

    await userEvent.type(screen.getByLabelText('Novo valor'), '{Escape}')
    expect(screen.queryByLabelText('Novo valor')).not.toBeInTheDocument()
    expect(requests.some(({ method }) => method === 'PUT')).toBe(false)
  })

  it('should delete only after the confirmation', async () => {
    const requests = startBackend()
    renderApp(`/${resource}`)
    const wasDeleted = () => requests.some(({ method }) => method === 'DELETE')

    await userEvent.click(await screen.findByRole('button', { name: /^Excluir Água/ }))
    await userEvent.click(screen.getByRole('button', { name: 'Cancelar' }))
    expect(wasDeleted()).toBe(false)

    await userEvent.click(screen.getByRole('button', { name: /^Excluir Água/ }))
    await userEvent.click(screen.getByRole('button', { name: 'Excluir' }))
    await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument())
    expect(wasDeleted()).toBe(true)
  })

  it('should go to the last page when the current one became empty', async () => {
    startBackend(pageOf([], { page: 2, totalItems: 40, totalPages: 2 }))
    const router = renderApp(`/${resource}?year=all&page=2`)

    await waitFor(() => expect(router.state.location.search).toBe('?year=all&page=1'))
  })

  it('should ask for a type before the first entry', async () => {
    fakeBackend({ [`GET /api/${types}`]: () => json([]) })
    renderApp(`/${resource}`)

    expect(await screen.findByRole('link', { name: 'Cadastrar tipos' })).toHaveAttribute(
      'href',
      `/${types}`,
    )
    expect(screen.queryByRole('button', { name: newLabel })).not.toBeInTheDocument()
  })
})
