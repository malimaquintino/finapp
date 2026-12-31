import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { fakeBackend, json } from '@/test/fakeBackend'
import { renderApp } from '@/test/renderApp'

describe('IncomeTypesPage', () => {
  it('should create a type with a nature', async () => {
    const requests = fakeBackend({
      'GET /api/income-types': () => json([]),
      'POST /api/income-types': () => json({}, 201),
    })
    renderApp('/income-types')

    await userEvent.click(await screen.findByRole('button', { name: 'Novo tipo' }))
    await userEvent.type(screen.getByLabelText('Nome'), 'Salário')
    await userEvent.selectOptions(screen.getByLabelText(/Natureza/), 'Fixo')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(await screen.findByText('Tipo de receita salvo.')).toBeInTheDocument()
    expect(requests.find(({ method }) => method === 'POST')?.body).toEqual({
      name: 'Salário',
      nature: 'FIXED',
    })
  })

  it('should remove the nature', async () => {
    const requests = fakeBackend({
      'GET /api/income-types': () => json([{ id: 1, name: 'Salário', nature: 'FIXED' }]),
      'PUT /api/income-types/1': () => json({}),
    })
    renderApp('/income-types')

    await userEvent.click(await screen.findByRole('button', { name: 'Editar Salário' }))
    await userEvent.selectOptions(screen.getByLabelText(/Natureza/), 'Não informada')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    await screen.findByText('Tipo de receita salvo.')
    expect(requests.find(({ method }) => method === 'PUT')?.body).toEqual({
      name: 'Salário',
      nature: null,
    })
  })
})
