import { CatalogPage } from '@/components/CatalogPage'
import { useExpenseClassifications } from '@/features/expense-classifications/api'
import { ExpenseClassificationForm } from '@/features/expense-classifications/ExpenseClassificationForm'

export function ExpenseClassificationsPage() {
  return (
    <CatalogPage
      title="Classificações de gasto"
      description="Etiquetas para agrupar os tipos de gasto, como Fixo ou Desnecessário."
      newLabel="Nova classificação"
      emptyMessage="Nenhuma classificação cadastrada. Elas são opcionais."
      query={useExpenseClassifications()}
      renderForm={(classification, close) => (
        <ExpenseClassificationForm classification={classification} onClose={close} />
      )}
    />
  )
}
