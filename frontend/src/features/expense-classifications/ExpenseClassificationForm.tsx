import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { FormDialog } from '@/components/FormDialog'
import { FormField } from '@/components/FormField'
import { Input } from '@/components/ui/input'
import {
  type ExpenseClassification,
  useSaveExpenseClassification,
} from '@/features/expense-classifications/api'
import { showApiError } from '@/lib/formErrors'
import { showToast } from '@/lib/toast'
import { nameSchema } from '@/lib/validation'

const schema = z.object({ name: nameSchema(60) })

interface ExpenseClassificationFormProps {
  /** Without it, the form creates a new one. */
  classification?: ExpenseClassification
  onClose: () => void
}

export function ExpenseClassificationForm({
  classification,
  onClose,
}: ExpenseClassificationFormProps) {
  const { mutateAsync: save } = useSaveExpenseClassification()
  const { register, handleSubmit, setError, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { name: classification?.name ?? '' },
  })
  const { errors, isSubmitting } = formState

  const submit = handleSubmit(async (values) => {
    try {
      await save({ id: classification?.id, ...values })
      showToast('Classificação salva.')
      onClose()
    } catch (error) {
      showApiError(error, setError, ['name'])
    }
  })

  return (
    <FormDialog
      title={classification ? 'Editar classificação' : 'Nova classificação'}
      error={errors.root?.message}
      isSaving={isSubmitting}
      onSubmit={submit}
      onClose={onClose}
    >
      <FormField label="Nome" error={errors.name?.message}>
        {(control) => (
          <Input {...control} {...register('name')} placeholder="Ex.: Fixo" autoComplete="off" />
        )}
      </FormField>
    </FormDialog>
  )
}
