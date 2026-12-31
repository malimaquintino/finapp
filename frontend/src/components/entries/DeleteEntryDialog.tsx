import { type Entry, type EntryResource, useDeleteEntry } from '@/components/entries/entryApi'
import type { EntryTexts } from '@/components/entries/entryTexts'
import {
  AlertDialog,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import { formatDate } from '@/lib/date'
import { formatCurrency } from '@/lib/money'
import { showToast } from '@/lib/toast'

interface DeleteEntryDialogProps {
  resource: EntryResource
  texts: EntryTexts
  entry: Entry
  onClose: () => void
}

export function DeleteEntryDialog({ resource, texts, entry, onClose }: DeleteEntryDialogProps) {
  const { mutate: remove, isPending, error } = useDeleteEntry(resource)

  function confirm() {
    remove(entry.id, {
      onSuccess: () => {
        showToast(texts.deleted)
        onClose()
      },
    })
  }

  return (
    <AlertDialog open onOpenChange={onClose}>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{texts.deleteTitle}</AlertDialogTitle>
          <AlertDialogDescription>
            {entry.typeName}, {formatCurrency(entry.amount)}, em {formatDate(entry.entryDate)}. Os
            outros meses não mudam. Não é possível desfazer.
          </AlertDialogDescription>
        </AlertDialogHeader>
        {error && (
          <p role="alert" className="text-sm text-destructive">
            {error.message}
          </p>
        )}
        <AlertDialogFooter>
          <AlertDialogCancel>Cancelar</AlertDialogCancel>
          <Button variant="destructive" disabled={isPending} onClick={confirm}>
            {isPending ? 'Excluindo…' : 'Excluir'}
          </Button>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
