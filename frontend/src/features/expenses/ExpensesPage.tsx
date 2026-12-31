import { EntriesPage } from '@/components/entries/EntriesPage'
import type { EntryTexts } from '@/components/entries/entryTexts'
import { useExpenseTypes } from '@/features/expense-types/api'

const TEXTS: EntryTexts = {
  title: 'Gastos',
  description: 'Lance o que você gastou ou vai gastar.',
  newLabel: 'Novo gasto',
  editLabel: 'Editar gasto',
  typePath: '/expense-types',
  noTypes: 'Antes de lançar um gasto, cadastre ao menos um tipo, como Mercado ou Água.',
  createdOne: (date) => `Gasto lançado em ${date}.`,
  createdMany: (count) => `${count} gastos lançados, um por mês.`,
  updated: 'Gasto atualizado.',
  deleted: 'Gasto excluído.',
  deleteTitle: 'Excluir este gasto?',
}

export function ExpensesPage() {
  return <EntriesPage resource="expenses" texts={TEXTS} typesQuery={useExpenseTypes()} />
}
