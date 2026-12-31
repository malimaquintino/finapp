import { zodResolver } from '@hookform/resolvers/zod'
import { type Control, Controller, useForm, useWatch } from 'react-hook-form'
import type { z } from 'zod'
import { AmountInput } from '@/components/AmountInput'
import {
  type Entry,
  type EntryResource,
  useCreateEntry,
  useUpdateEntry,
} from '@/components/entries/entryApi'
import {
  DEFAULT_RECURRENCE,
  entrySchema,
  isValidEntryDate,
  isValidRecurrence,
  MAX_RECURRENCE,
  MIN_RECURRENCE,
} from '@/components/entries/entrySchema'
import type { EntryTexts } from '@/components/entries/entryTexts'
import { FormDialog } from '@/components/FormDialog'
import { FormField } from '@/components/FormField'
import { SearchSelect } from '@/components/SearchSelect'
import { Checkbox } from '@/components/ui/checkbox'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { addMonths, formatDate, MAX_YEAR, MIN_YEAR, today } from '@/lib/date'
import { showApiError } from '@/lib/formErrors'
import { formatAmount } from '@/lib/money'
import { showToast } from '@/lib/toast'

export interface EntryTypeOption {
  id: number
  name: string
}

/** What is typed, always as text, and what comes out of the validation. */
type FormInput = z.input<typeof entrySchema>
type FormOutput = z.output<typeof entrySchema>

interface EntryFormProps {
  resource: EntryResource
  texts: EntryTexts
  types: EntryTypeOption[]
  /** Without it, the form creates a new one. */
  entry?: Entry
  onClose: () => void
}

export function EntryForm({ resource, texts, types, entry, onClose }: EntryFormProps) {
  const { mutateAsync: create } = useCreateEntry(resource)
  const { mutateAsync: update } = useUpdateEntry(resource)
  const { register, control, handleSubmit, setError, resetField, formState } = useForm<
    FormInput,
    unknown,
    FormOutput
  >({
    resolver: zodResolver(entrySchema),
    defaultValues: {
      typeId: String(entry?.typeId ?? ''),
      amount: entry ? formatAmount(entry.amount) : '',
      entryDate: entry?.entryDate ?? today(),
      description: entry?.description ?? '',
      isRecurring: false,
      recurrenceCount: DEFAULT_RECURRENCE,
    },
  })
  const { errors, isSubmitting } = formState
  const isRecurring = useWatch({ control, name: 'isRecurring' })

  const submit = handleSubmit(async ({ isRecurring, recurrenceCount, ...values }) => {
    try {
      if (entry) {
        await update({ id: entry.id, ...values })
        showToast(texts.updated)
      } else {
        const created = await create(isRecurring ? { ...values, recurrenceCount } : values)
        showToast(
          created.length === 1
            ? texts.createdOne(formatDate(values.entryDate))
            : texts.createdMany(created.length),
        )
      }
      onClose()
    } catch (error) {
      showApiError(error, setError, [
        'typeId',
        'amount',
        'entryDate',
        'description',
        'recurrenceCount',
      ])
    }
  })

  return (
    <FormDialog
      title={entry ? texts.editLabel : texts.newLabel}
      error={errors.root?.message}
      isSaving={isSubmitting}
      onSubmit={submit}
      onClose={onClose}
    >
      <FormField label="Tipo" error={errors.typeId?.message}>
        {(attributes) => (
          <Controller
            control={control}
            name="typeId"
            render={({ field }) => (
              <SearchSelect
                {...attributes}
                ref={field.ref}
                options={types}
                value={field.value}
                onChange={field.onChange}
                placeholder="Escolha ou digite para pesquisar"
              />
            )}
          />
        )}
      </FormField>
      <div className="grid gap-5 sm:grid-cols-2">
        <FormField label="Valor (R$)" error={errors.amount?.message}>
          {(attributes) => (
            <AmountInput {...attributes} {...register('amount')} placeholder="0,00" />
          )}
        </FormField>
        <FormField label="Data" error={errors.entryDate?.message}>
          {(attributes) => (
            <Input
              {...attributes}
              {...register('entryDate')}
              type="date"
              min={`${MIN_YEAR}-01-01`}
              max={`${MAX_YEAR}-12-31`}
            />
          )}
        </FormField>
      </div>
      <FormField label="Descrição" optional error={errors.description?.message}>
        {(attributes) => (
          <Input {...attributes} {...register('description')} autoComplete="off" />
        )}
      </FormField>
      {!entry && (
        <div className="space-y-4 rounded-md border p-4">
          <Controller
            control={control}
            name="isRecurring"
            render={({ field }) => (
              <Label>
                <Checkbox
                  ref={field.ref}
                  checked={field.value}
                  onBlur={field.onBlur}
                  onCheckedChange={(checked) => {
                    field.onChange(checked === true)
                    // Hidden, an invalid count would block the form without showing why
                    resetField('recurrenceCount')
                  }}
                />
                Repetir todo mês
              </Label>
            )}
          />
          {isRecurring && (
            <>
              <FormField label="Quantas vezes" error={errors.recurrenceCount?.message}>
                {(attributes) => (
                  <Input
                    {...attributes}
                    {...register('recurrenceCount')}
                    type="number"
                    inputMode="numeric"
                    min={MIN_RECURRENCE}
                    max={MAX_RECURRENCE}
                  />
                )}
              </FormField>
              <RecurrenceSummary control={control} />
            </>
          )}
        </div>
      )}
    </FormDialog>
  )
}

interface RecurrenceSummaryProps {
  control: Control<FormInput, unknown, FormOutput>
}

/** "12 lançamentos, de 10/01/2026 a 10/12/2026". */
function RecurrenceSummary({ control }: RecurrenceSummaryProps) {
  const [entryDate, countText] = useWatch({ control, name: ['entryDate', 'recurrenceCount'] })
  const count = Number(countText)
  if (!isValidEntryDate(entryDate) || !isValidRecurrence(count)) {
    return null
  }
  const lastDate = addMonths(entryDate, count - 1)
  return (
    <p className="text-sm text-muted-foreground">
      {count} lançamentos, de {formatDate(entryDate)} a {formatDate(lastDate)}
    </p>
  )
}
