import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { fakeBackend, json } from '@/test/fakeBackend'
import { renderApp } from '@/test/renderApp'

const PATH = '/api/expense-classifications'

describe('ExpenseClassificationsPage', () => {
  it('should create a classification and refresh the list', async () => {
    const saved = [{ id: 1, name: 'Fixo' }]
    const requests = fakeBackend({
      [`GET ${PATH}`]: () => json(saved),
      [`POST ${PATH}`]: () => {
        saved.push({ id: 2, name: 'Desnecessário' })
        return json(saved[1], 201)
      },
    })
    renderApp('/expense-classifications')
    await screen.findByText('Fixo')

    await userEvent.click(screen.getByRole('button', { name: 'Nova classificação' }))
    await userEvent.type(screen.getByLabelText('Nome'), '  Desnecessário ')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(await screen.findByText('Desnecessário')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(requests.find(({ method }) => method === 'POST')?.body).toEqual({ name: 'Desnecessário' })
  })

  it('should show the duplicated name error in the form when editing', async () => {
    fakeBackend({
      [`GET ${PATH}`]: () => json([{ id: 1, name: 'Fixo' }]),
      [`PUT ${PATH}/1`]: () => json({ detail: 'Já existe uma classificação com esse nome.' }, 409),
    })
    renderApp('/expense-classifications')

    await userEvent.click(await screen.findByRole('button', { name: 'Editar Fixo' }))
    const dialog = within(screen.getByRole('dialog'))
    expect(dialog.getByLabelText('Nome')).toHaveValue('Fixo')
    await userEvent.click(dialog.getByRole('button', { name: 'Salvar' }))

    expect(await dialog.findByRole('alert')).toHaveTextContent(
      'Já existe uma classificação com esse nome.',
    )
  })

  it('should require the name without calling the backend', async () => {
    const requests = fakeBackend({ [`GET ${PATH}`]: () => json([]) })
    renderApp('/expense-classifications')

    await userEvent.click(await screen.findByRole('button', { name: 'Nova classificação' }))
    await userEvent.type(screen.getByLabelText('Nome'), '   ')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(await screen.findByText('Informe o nome.')).toBeInTheDocument()
    expect(requests.every(({ method }) => method === 'GET')).toBe(true)
  })

  it('should not offer to delete', async () => {
    fakeBackend({ [`GET ${PATH}`]: () => json([{ id: 1, name: 'Fixo' }]) })
    renderApp('/expense-classifications')

    await screen.findByText('Fixo')
    expect(screen.queryByRole('button', { name: /excluir/i })).not.toBeInTheDocument()
  })

  it('should explain the error when the backend is off', async () => {
    fakeBackend({ [`GET ${PATH}`]: () => new Response('', { status: 500 }) })
    renderApp('/expense-classifications')

    const alert = await screen.findByRole('alert', undefined, { timeout: 3000 })
    expect(alert).toHaveTextContent('Verifique se o backend está no ar')
    expect(within(alert).getByRole('button', { name: 'Tentar de novo' })).toBeEnabled()
  })
})
