import { zodResolver } from '@hookform/resolvers/zod'
import { CheckIcon, XIcon } from 'lucide-react'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { type Entry, type EntryResource, useUpdateEntry } from '@/components/entries/entryApi'
import { amountSchema } from '@/components/entries/entrySchema'
import { AmountInput } from '@/components/AmountInput'
import { Button } from '@/components/ui/button'
import { showApiError } from '@/lib/formErrors'
import { formatAmount, formatCurrency } from '@/lib/money'
import { showToast } from '@/lib/toast'

const schema = z.object({ amount: amountSchema })

interface EntryAmountProps {
  resource: EntryResource
  entry: Entry
}

/** The amount in the list. A click turns it into a field, to replace the estimate by the real amount. */
export function EntryAmount({ resource, entry }: EntryAmountProps) {
  const [isEditing, setIsEditing] = useState(false)

  if (isEditing) {
    return <AmountForm resource={resource} entry={entry} onClose={() => setIsEditing(false)} />
  }
  return (
    <button
      type="button"
      title="Clique para mudar o valor"
      aria-label={`Mudar o valor de ${entry.typeName}: ${formatCurrency(entry.amount)}`}
      onClick={() => setIsEditing(true)}
      className="rounded-sm px-1 py-1 font-medium tabular-nums underline decoration-muted-foreground/60 decoration-dotted underline-offset-4 outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      {formatCurrency(entry.amount)}
    </button>
  )
}

interface AmountFormProps extends EntryAmountProps {
  onClose: () => void
}

function AmountForm({ resource, entry, onClose }: AmountFormProps) {
  const { mutateAsync: update } = useUpdateEntry(resource)
  const { register, handleSubmit, setError, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { amount: formatAmount(entry.amount) },
  })
  const { errors, isSubmitting } = formState
  const error = errors.amount?.message ?? errors.root?.message

  const submit = handleSubmit(async ({ amount }) => {
    try {
      await update({ ...entry, amount })
      showToast('Valor atualizado.')
      onClose()
    } catch (error) {
      showApiError(error, setError, ['amount'])
    }
  })

  return (
    <form
      noValidate
      onSubmit={submit}
      onKeyDown={(event) => {
        if (event.key === 'Escape') {
          onClose()
        }
      }}
    >
      <div className="flex items-center justify-end gap-1">
        <AmountInput
          {...register('amount')}
          autoFocus
          onFocus={(event) => event.target.select()}
          aria-label="Novo valor"
          aria-invalid={error !== undefined}
          className="h-8 w-24 text-right"
        />
        <Button type="submit" size="icon-sm" disabled={isSubmitting} aria-label="Salvar valor">
          <CheckIcon />
        </Button>
        <Button
          type="button"
          size="icon-sm"
          variant="ghost"
          aria-label="Cancelar"
          onClick={onClose}
        >
          <XIcon />
        </Button>
      </div>
      {error !== undefined && (
        <p role="alert" className="mt-1 text-right text-xs whitespace-normal text-destructive">
          {error}
        </p>
      )}
    </form>
  )
}
