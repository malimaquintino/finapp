import { EntriesPage } from '@/components/entries/EntriesPage'
import type { EntryTexts } from '@/components/entries/entryTexts'
import { useIncomeTypes } from '@/features/income-types/api'

const TEXTS: EntryTexts = {
  title: 'Receitas',
  description: 'Lance o que você recebeu ou vai receber.',
  newLabel: 'Nova receita',
  editLabel: 'Editar receita',
  typePath: '/income-types',
  noTypes: 'Antes de lançar uma receita, cadastre ao menos um tipo, como Salário.',
  createdOne: (date) => `Receita lançada em ${date}.`,
  createdMany: (count) => `${count} receitas lançadas, uma por mês.`,
  updated: 'Receita atualizada.',
  deleted: 'Receita excluída.',
  deleteTitle: 'Excluir esta receita?',
}

export function IncomesPage() {
  return <EntriesPage resource="incomes" texts={TEXTS} typesQuery={useIncomeTypes()} />
}
