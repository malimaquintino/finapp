import { CheckCircle2Icon } from 'lucide-react'
import { Toast } from 'radix-ui'
import { useToastMessage } from '@/lib/toast'

export function Toaster() {
  const message = useToastMessage()

  return (
    <Toast.Provider duration={4000} label="Aviso">
      {message && (
        <Toast.Root
          key={message.id}
          className="flex items-center gap-3 rounded-lg border bg-popover p-4 text-sm text-popover-foreground shadow-lg data-[state=closed]:hidden data-[state=open]:animate-in data-[state=open]:slide-in-from-bottom-4"
        >
          <CheckCircle2Icon className="size-5 shrink-0 text-positive" aria-hidden />
          <Toast.Description>{message.text}</Toast.Description>
        </Toast.Root>
      )}
      <Toast.Viewport
        label="Avisos ({hotkey})"
        className="fixed right-4 bottom-4 z-50 w-[min(22rem,calc(100vw-2rem))] outline-none"
      />
    </Toast.Provider>
  )
}
