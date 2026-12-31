import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { FormDialog } from '@/components/FormDialog'
import { FormField } from '@/components/FormField'
import { Input } from '@/components/ui/input'
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select'
import {
  INCOME_NATURE_LABELS,
  type IncomeType,
  useSaveIncomeType,
} from '@/features/income-types/api'
import { showApiError } from '@/lib/formErrors'
import { showToast } from '@/lib/toast'
import { nameSchema } from '@/lib/validation'

const schema = z.object({
  name: nameSchema(80),
  // A <select> only has text: empty means "not informed"
  nature: z.enum(['', 'FIXED', 'VARIABLE']).transform((nature) => (nature === '' ? null : nature)),
})

interface IncomeTypeFormProps {
  /** Without it, the form creates a new one. */
  incomeType?: IncomeType
  onClose: () => void
}

export function IncomeTypeForm({ incomeType, onClose }: IncomeTypeFormProps) {
  const { mutateAsync: save } = useSaveIncomeType()
  const { register, handleSubmit, setError, formState } = useForm<
    z.input<typeof schema>,
    unknown,
    z.output<typeof schema>
  >({
    resolver: zodResolver(schema),
    defaultValues: { name: incomeType?.name ?? '', nature: incomeType?.nature ?? '' },
  })
  const { errors, isSubmitting } = formState

  const submit = handleSubmit(async (values) => {
    try {
      await save({ id: incomeType?.id, ...values })
      showToast('Tipo de receita salvo.')
      onClose()
    } catch (error) {
      showApiError(error, setError, ['name', 'nature'])
    }
  })

  return (
    <FormDialog
      title={incomeType ? 'Editar tipo de receita' : 'Novo tipo de receita'}
      error={errors.root?.message}
      isSaving={isSubmitting}
      onSubmit={submit}
      onClose={onClose}
    >
      <FormField label="Nome" error={errors.name?.message}>
        {(control) => (
          <Input {...control} {...register('name')} placeholder="Ex.: Salário" autoComplete="off" />
        )}
      </FormField>
      <FormField label="Natureza" optional error={errors.nature?.message}>
        {(control) => (
          <NativeSelect {...control} {...register('nature')}>
            <NativeSelectOption value="">Não informada</NativeSelectOption>
            {Object.entries(INCOME_NATURE_LABELS).map(([nature, label]) => (
              <NativeSelectOption key={nature} value={nature}>
                {label}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        )}
      </FormField>
    </FormDialog>
  )
}
