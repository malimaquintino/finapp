import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { AnnualReport, MonthlyAmounts } from '@/features/report/api'
import { fakeBackend, json } from '@/test/fakeBackend'
import { renderApp } from '@/test/renderApp'

function amounts(byMonth: Record<number, number>): MonthlyAmounts {
  const monthlyAmounts = Array.from({ length: 12 }, (_, index) => byMonth[index + 1] ?? 0)
  return { monthlyAmounts, total: monthlyAmounts.reduce((sum, amount) => sum + amount, 0) }
}

/** The example in section 4 of the specification. */
const REPORT_2026: AnnualReport = {
  year: 2026,
  rows: [
    { typeId: 1, typeName: 'Água', ...amounts({ 1: 100 }) },
    { typeId: 2, typeName: 'Mercado', ...amounts({ 1: 1000, 12: 450 }) },
    { typeId: 3, typeName: 'Parcela do carro', ...amounts({ 1: 900, 2: 900 }) },
  ],
  incomeTotals: amounts({ 1: 3000, 2: 800 }),
  expenseTotals: amounts({ 1: 2000, 2: 900, 12: 450 }),
  balance: amounts({ 1: 1000, 2: -100, 12: -450 }),
}

const EMPTY_2025: AnnualReport = {
  year: 2025,
  rows: [],
  incomeTotals: amounts({}),
  expenseTotals: amounts({}),
  balance: amounts({}),
}

function cellsOf(rowName: string) {
  const row = screen.getByRole('row', { name: new RegExp(`^${rowName}`) })
  return within(row).getAllByRole('cell')
}

describe('ReportPage', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date('2026-02-15T12:00:00-03:00') })
    fakeBackend({
      'GET /api/reports/years': () => json([2026, 2025]),
      'GET /api/reports/annual': ({ url }) =>
        json(url.includes('year=2025') ? EMPTY_2025 : REPORT_2026),
    })
  })

  it('should show the types, then the totals and the balance at the end', async () => {
    renderApp('/')
    await screen.findByRole('table')

    const names = screen.getAllByRole('rowheader').map(({ textContent }) => textContent)
    expect(names).toEqual([
      'Água',
      'Mercado',
      'Parcela do carro',
      'Total de receitas',
      'Total de gastos',
      'Saldo',
    ])
    const market = cellsOf('Mercado')
    expect(market).toHaveLength(13)
    expect(market[0]).toHaveTextContent('R$ 1.000,00')
    expect(market[1]).toHaveTextContent('R$ 0,00')
    expect(market[12]).toHaveTextContent('R$ 1.450,00')
  })

  it('should show a negative balance with sign and color', async () => {
    renderApp('/')
    await screen.findByRole('table')

    const [january, february] = cellsOf('Saldo')
    expect(february).toHaveTextContent('-R$ 100,00')
    expect(february).toHaveClass('text-destructive')
    expect(january).not.toHaveClass('text-destructive')
  })

  it('should highlight the current month', async () => {
    renderApp('/')
    await screen.findByRole('table')

    const highlighted = screen
      .getAllByRole('columnheader')
      .filter((header) => header.hasAttribute('aria-current'))
    expect(highlighted.map(({ textContent }) => textContent)).toEqual(['Fev'])
  })

  it('should show only the totals in a year without entries', async () => {
    renderApp('/')
    await screen.findByRole('table')

    await userEvent.selectOptions(screen.getByLabelText('Ano'), '2025')

    expect(await screen.findByText('Nenhum lançamento em 2025.')).toBeInTheDocument()
    expect(screen.getAllByRole('rowheader')).toHaveLength(3)
  })
})
