import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { FormDialog } from '@/components/FormDialog'
import { FormField } from '@/components/FormField'
import { Input } from '@/components/ui/input'
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select'
import type { ExpenseClassification } from '@/features/expense-classifications/api'
import { type ExpenseType, useSaveExpenseType } from '@/features/expense-types/api'
import { showApiError } from '@/lib/formErrors'
import { showToast } from '@/lib/toast'
import { nameSchema } from '@/lib/validation'

const schema = z.object({
  name: nameSchema(80),
  // A <select> only has text: empty means "no classification"
  classificationId: z.string().transform((id) => (id === '' ? null : Number(id))),
})

interface ExpenseTypeFormProps {
  /** Without it, the form creates a new one. */
  expenseType?: ExpenseType
  classifications: ExpenseClassification[]
  onClose: () => void
}

export function ExpenseTypeForm({ expenseType, classifications, onClose }: ExpenseTypeFormProps) {
  const { mutateAsync: save } = useSaveExpenseType()
  const { register, handleSubmit, setError, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: {
      name: expenseType?.name ?? '',
      classificationId: String(expenseType?.classificationId ?? ''),
    },
  })
  const { errors, isSubmitting } = formState

  const submit = handleSubmit(async (values) => {
    try {
      await save({ id: expenseType?.id, ...values })
      showToast('Tipo de gasto salvo.')
      onClose()
    } catch (error) {
      showApiError(error, setError, ['name', 'classificationId'])
    }
  })

  return (
    <FormDialog
      title={expenseType ? 'Editar tipo de gasto' : 'Novo tipo de gasto'}
      error={errors.root?.message}
      isSaving={isSubmitting}
      onSubmit={submit}
      onClose={onClose}
    >
      <FormField label="Nome" error={errors.name?.message}>
        {(control) => (
          <Input {...control} {...register('name')} placeholder="Ex.: Mercado" autoComplete="off" />
        )}
      </FormField>
      <FormField label="Classificação" optional error={errors.classificationId?.message}>
        {(control) => (
          <NativeSelect {...control} {...register('classificationId')}>
            <NativeSelectOption value="">Sem classificação</NativeSelectOption>
            {classifications.map(({ id, name }) => (
              <NativeSelectOption key={id} value={id}>
                {name}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        )}
      </FormField>
    </FormDialog>
  )
}
