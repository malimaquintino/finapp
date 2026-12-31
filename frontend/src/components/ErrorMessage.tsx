import { TriangleAlertIcon } from 'lucide-react'
import { Button } from '@/components/ui/button'

interface ErrorMessageProps {
  message: string
  isRetrying: boolean
  onRetry: () => void
}

export function ErrorMessage({ message, isRetrying, onRetry }: ErrorMessageProps) {
  return (
    <div
      role="alert"
      className="flex flex-col items-center gap-4 rounded-lg border bg-card px-6 py-12 text-center"
    >
      <TriangleAlertIcon className="size-8 text-destructive" aria-hidden />
      <p className="max-w-md">{message}</p>
      <Button variant="outline" onClick={onRetry} disabled={isRetrying}>
        {isRetrying ? 'Tentando…' : 'Tentar de novo'}
      </Button>
    </div>
  )
}
