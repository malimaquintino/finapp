import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { beforeEach, describe, expect, it } from 'vitest'
import { FormDialog } from '@/components/FormDialog'
import { SearchSelect } from '@/components/SearchSelect'

const OPTIONS = [
  { id: 1, name: 'Água' },
  { id: 2, name: 'Mercado' },
  { id: 3, name: 'Parcela do carro' },
]

let submits: number
let closes: number

function TestForm() {
  const [value, setValue] = useState('2')
  return (
    <FormDialog
      title="Teste"
      isSaving={false}
      onSubmit={(event) => {
        event.preventDefault()
        submits++
      }}
      onClose={() => closes++}
    >
      <label htmlFor="type">Tipo</label>
      <SearchSelect
        id="type"
        aria-invalid={false}
        aria-describedby={undefined}
        ref={null}
        options={OPTIONS}
        value={value}
        onChange={setValue}
        placeholder=""
      />
      <output>{value}</output>
    </FormDialog>
  )
}

const field = () => screen.getByRole('combobox', { name: 'Tipo' })
const optionNames = () => screen.queryAllByRole('option').map(({ textContent }) => textContent)

describe('SearchSelect', () => {
  beforeEach(() => {
    submits = 0
    closes = 0
    render(<TestForm />)
  })

  it('should show every option on click and choose with the mouse', async () => {
    expect(field()).toHaveValue('Mercado')
    await userEvent.click(field())
    expect(optionNames()).toEqual(['Água', 'Mercado', 'Parcela do carro'])

    await userEvent.click(screen.getByRole('option', { name: 'Parcela do carro' }))

    expect(field()).toHaveValue('Parcela do carro')
    expect(optionNames()).toEqual([])
    expect(screen.getByText('3')).toBeInTheDocument()
  })

  it('should replace the current name and filter ignoring case and accents', async () => {
    await userEvent.click(field())
    await userEvent.keyboard('AGUA')

    expect(field()).toHaveValue('AGUA')
    expect(optionNames()).toEqual(['Água'])
  })

  it('should choose with the arrows and Enter without sending the form', async () => {
    await userEvent.click(field())
    await userEvent.keyboard('{ArrowDown}{Enter}')

    expect(field()).toHaveValue('Parcela do carro')
    expect(submits).toBe(0)
  })

  it('should choose the first match with Tab', async () => {
    await userEvent.click(field())
    await userEvent.keyboard('carro{Tab}')

    expect(field()).toHaveValue('Parcela do carro')
    expect(field()).not.toHaveFocus()
  })

  it('should keep the current option when nothing is found', async () => {
    await userEvent.click(field())
    await userEvent.keyboard('xyz')
    expect(screen.getByText('Nenhuma opção encontrada.')).toBeInTheDocument()

    await userEvent.keyboard('{Enter}{Tab}')

    expect(field()).toHaveValue('Mercado')
  })

  it('should close only the list with Esc', async () => {
    await userEvent.click(field())
    await userEvent.keyboard('{Escape}')
    expect(optionNames()).toEqual([])
    expect(closes).toBe(0)

    await userEvent.keyboard('{Escape}')
    expect(closes).toBe(1)
  })
})
