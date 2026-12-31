import { Link } from 'react-router'
import { EmptyState } from '@/components/EmptyState'
import { Button } from '@/components/ui/button'

export function NotFoundPage() {
  return (
    <EmptyState message="Esta página não existe.">
      <Button asChild>
        <Link to="/">Ir para o relatório</Link>
      </Button>
    </EmptyState>
  )
}
