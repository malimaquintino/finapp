import type { UseQueryResult } from '@tanstack/react-query'
import { PencilIcon, PlusIcon } from 'lucide-react'
import { type ReactNode, useState } from 'react'
import { EmptyState } from '@/components/EmptyState'
import { PageHeader } from '@/components/PageHeader'
import { QueryState } from '@/components/QueryState'
import { Button } from '@/components/ui/button'

interface CatalogItem {
  id: number
  name: string
}

interface CatalogPageProps<T extends CatalogItem> {
  title: string
  description: string
  newLabel: string
  emptyMessage: string
  query: UseQueryResult<T[]>
  /** What is shown beside the name, such as a tag. */
  renderDetail?: (item: T) => ReactNode
  /** The form of the item, or of a new one when there is no item. */
  renderForm: (item: T | undefined, close: () => void) => ReactNode
}

/** List with "new" and "edit", shared by classifications and types. None of them can be deleted. */
export function CatalogPage<T extends CatalogItem>({
  title,
  description,
  newLabel,
  emptyMessage,
  query,
  renderDetail,
  renderForm,
}: CatalogPageProps<T>) {
  const [form, setForm] = useState<{ item?: T } | null>(null)

  const newButton = (
    <Button onClick={() => setForm({})}>
      <PlusIcon aria-hidden />
      {newLabel}
    </Button>
  )

  return (
    <div className="mx-auto max-w-3xl">
      <PageHeader title={title} description={description} action={newButton} />
      <QueryState query={query}>
        {(items) =>
          items.length === 0 ? (
            <EmptyState message={emptyMessage} />
          ) : (
            <ul className="divide-y rounded-lg border bg-card">
              {items.map((item) => (
                <li key={item.id} className="flex items-center gap-3 px-4 py-2.5">
                  <span className="min-w-0 flex-1 break-words">{item.name}</span>
                  {renderDetail?.(item)}
                  <Button
                    variant="ghost"
                    size="sm"
                    aria-label={`Editar ${item.name}`}
                    onClick={() => setForm({ item })}
                  >
                    <PencilIcon aria-hidden />
                    Editar
                  </Button>
                </li>
              ))}
            </ul>
          )
        }
      </QueryState>
      {form && renderForm(form.item, () => setForm(null))}
    </div>
  )
}
