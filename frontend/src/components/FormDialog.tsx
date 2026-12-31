import type { FormEventHandler, ReactNode } from 'react'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'

interface FormDialogProps {
  title: string
  error?: string
  isSaving: boolean
  onSubmit: FormEventHandler<HTMLFormElement>
  onClose: () => void
  children: ReactNode
}

/** Window with a form. It is open while it is on the screen: the parent shows and removes it. */
export function FormDialog({
  title,
  error,
  isSaving,
  onSubmit,
  onClose,
  children,
}: FormDialogProps) {
  return (
    <Dialog open onOpenChange={onClose}>
      <DialogContent
        aria-describedby={undefined}
        className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-md"
        // A click outside by accident must not throw away what was typed
        onInteractOutside={(event) => event.preventDefault()}
        // With a list of options open, Esc closes only the list
        onEscapeKeyDown={(event) => {
          if (event.target instanceof Element && event.target.ariaExpanded === 'true') {
            event.preventDefault()
          }
        }}
      >
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
        </DialogHeader>
        <form noValidate onSubmit={onSubmit} className="space-y-5">
          {children}
          {error !== undefined && (
            <p role="alert" className="text-sm text-destructive">
              {error}
            </p>
          )}
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={isSaving}>
              {isSaving ? 'Salvando…' : 'Salvar'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
