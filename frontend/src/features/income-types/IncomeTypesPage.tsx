import { CatalogPage } from '@/components/CatalogPage'
import { Badge } from '@/components/ui/badge'
import { INCOME_NATURE_LABELS, useIncomeTypes } from '@/features/income-types/api'
import { IncomeTypeForm } from '@/features/income-types/IncomeTypeForm'

export function IncomeTypesPage() {
  return (
    <CatalogPage
      title="Tipos de receita"
      description="De onde vem o dinheiro: Salário, Freelance, Aluguel."
      newLabel="Novo tipo"
      emptyMessage="Nenhum tipo de receita cadastrado. Crie o primeiro para poder lançar receitas."
      query={useIncomeTypes()}
      renderDetail={({ nature }) =>
        nature && <Badge variant="secondary">{INCOME_NATURE_LABELS[nature]}</Badge>
      }
      renderForm={(incomeType, close) => <IncomeTypeForm incomeType={incomeType} onClose={close} />}
    />
  )
}
