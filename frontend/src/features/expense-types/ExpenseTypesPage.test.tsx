import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { fakeBackend, json } from '@/test/fakeBackend'
import { renderApp } from '@/test/renderApp'

const WATER = { id: 4, name: 'Água', classificationId: 1, classificationName: 'Fixo' }

function startBackend() {
  return fakeBackend({
    'GET /api/expense-classifications': () => json([{ id: 1, name: 'Fixo' }]),
    'GET /api/expense-types': () => json([WATER]),
    'POST /api/expense-types': () => json({}, 201),
    'PUT /api/expense-types/4': () => json({}),
  })
}

describe('ExpenseTypesPage', () => {
  it('should create a type without a classification', async () => {
    const requests = startBackend()
    renderApp('/expense-types')

    await userEvent.click(await screen.findByRole('button', { name: 'Novo tipo' }))
    await userEvent.type(screen.getByLabelText('Nome'), 'Mercado')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(await screen.findByText('Tipo de gasto salvo.')).toBeInTheDocument()
    expect(requests.find(({ method }) => method === 'POST')?.body).toEqual({
      name: 'Mercado',
      classificationId: null,
    })
  })

  it('should keep the classification when only the name is edited', async () => {
    const requests = startBackend()
    renderApp('/expense-types')

    await userEvent.click(await screen.findByRole('button', { name: 'Editar Água' }))
    expect(screen.getByLabelText(/Classificação/)).toHaveDisplayValue('Fixo')
    await userEvent.type(screen.getByLabelText('Nome'), ' e esgoto')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    await screen.findByText('Tipo de gasto salvo.')
    expect(requests.find(({ method }) => method === 'PUT')?.body).toEqual({
      name: 'Água e esgoto',
      classificationId: 1,
    })
  })

  it('should remove the classification', async () => {
    const requests = startBackend()
    renderApp('/expense-types')

    await userEvent.click(await screen.findByRole('button', { name: 'Editar Água' }))
    await userEvent.selectOptions(screen.getByLabelText(/Classificação/), 'Sem classificação')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    await screen.findByText('Tipo de gasto salvo.')
    expect(requests.find(({ method }) => method === 'PUT')?.body).toEqual({
      name: 'Água',
      classificationId: null,
    })
  })
})
