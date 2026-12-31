import { CatalogPage } from '@/components/CatalogPage'
import { QueryState } from '@/components/QueryState'
import { Badge } from '@/components/ui/badge'
import { useExpenseClassifications } from '@/features/expense-classifications/api'
import { useExpenseTypes } from '@/features/expense-types/api'
import { ExpenseTypeForm } from '@/features/expense-types/ExpenseTypeForm'

export function ExpenseTypesPage() {
  const classificationsQuery = useExpenseClassifications()
  const expenseTypesQuery = useExpenseTypes()

  // The form needs the classifications: without the options, saving a type would remove the one it has
  return (
    <QueryState query={classificationsQuery}>
      {(classifications) => (
        <CatalogPage
          title="Tipos de gasto"
          description="Com o que você gasta: Água, Luz, Mercado."
          newLabel="Novo tipo"
          emptyMessage="Nenhum tipo de gasto cadastrado. Crie o primeiro para poder lançar gastos."
          query={expenseTypesQuery}
          renderDetail={({ classificationName }) =>
            classificationName && <Badge variant="secondary">{classificationName}</Badge>
          }
          renderForm={(expenseType, close) => (
            <ExpenseTypeForm
              expenseType={expenseType}
              classifications={classifications}
              onClose={close}
            />
          )}
        />
      )}
    </QueryState>
  )
}
