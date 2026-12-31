import { Button } from '@/components/ui/button'

/** Shown when a screen breaks because of a bug, instead of a blank page. */
export function UnexpectedErrorPage() {
  return (
    <main role="alert" className="flex min-h-dvh flex-col items-center justify-center gap-4 p-6 text-center">
      <p>Ocorreu um erro inesperado nesta tela.</p>
      <Button onClick={() => window.location.assign('/')}>Voltar ao início</Button>
    </main>
  )
}
