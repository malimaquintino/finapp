import type { UseQueryResult } from '@tanstack/react-query'
import { PlusIcon } from 'lucide-react'
import { useState } from 'react'
import { Link, Navigate, useSearchParams } from 'react-router'
import { EmptyState } from '@/components/EmptyState'
import { DeleteEntryDialog } from '@/components/entries/DeleteEntryDialog'
import { type Entry, type EntryResource, useEntries } from '@/components/entries/entryApi'
import { EntryFilterBar } from '@/components/entries/EntryFilterBar'
import { type EntryFilters, readFilters, writeFilters } from '@/components/entries/entryFilters'
import { EntryForm, type EntryTypeOption } from '@/components/entries/EntryForm'
import { EntryTable } from '@/components/entries/EntryTable'
import type { EntryTexts } from '@/components/entries/entryTexts'
import { PageHeader } from '@/components/PageHeader'
import { QueryState } from '@/components/QueryState'
import { Button } from '@/components/ui/button'
import { today } from '@/lib/date'

interface EntriesPageProps {
  resource: EntryResource
  texts: EntryTexts
  typesQuery: UseQueryResult<EntryTypeOption[]>
}

/** The window that is open over the list, if any. */
type OpenDialog = { kind: 'form'; entry?: Entry } | { kind: 'delete'; entry: Entry }

/** Screen of expenses and of incomes: filters, list, form and deletion. */
export function EntriesPage({ resource, texts, typesQuery }: EntriesPageProps) {
  const [dialog, setDialog] = useState<OpenDialog | null>(null)
  const closeDialog = () => setDialog(null)
  const hasTypes = typesQuery.data !== undefined && typesQuery.data.length > 0

  return (
    <div className="mx-auto max-w-5xl">
      <PageHeader
        title={texts.title}
        description={texts.description}
        action={
          hasTypes && (
            <Button onClick={() => setDialog({ kind: 'form' })}>
              <PlusIcon aria-hidden />
              {texts.newLabel}
            </Button>
          )
        }
      />
      <QueryState query={typesQuery}>
        {(types) =>
          types.length === 0 ? (
            <EmptyState message={texts.noTypes}>
              <Button asChild>
                <Link to={texts.typePath}>Cadastrar tipos</Link>
              </Button>
            </EmptyState>
          ) : (
            <>
              <EntryList
                resource={resource}
                types={types}
                onEdit={(entry) => setDialog({ kind: 'form', entry })}
                onDelete={(entry) => setDialog({ kind: 'delete', entry })}
              />
              {dialog?.kind === 'form' && (
                <EntryForm
                  resource={resource}
                  texts={texts}
                  types={types}
                  entry={dialog.entry}
                  onClose={closeDialog}
                />
              )}
            </>
          )
        }
      </QueryState>
      {dialog?.kind === 'delete' && (
        <DeleteEntryDialog
          resource={resource}
          texts={texts}
          entry={dialog.entry}
          onClose={closeDialog}
        />
      )}
    </div>
  )
}

interface EntryListProps {
  resource: EntryResource
  types: EntryTypeOption[]
  onEdit: (entry: Entry) => void
  onDelete: (entry: Entry) => void
}

function EntryList({ resource, types, onEdit, onDelete }: EntryListProps) {
  const [searchParams, setSearchParams] = useSearchParams()
  const filters = readFilters(searchParams, today())
  const query = useEntries(resource, filters)
  const changeFilters = (changed: EntryFilters) => setSearchParams(writeFilters(changed))

  return (
    <>
      <EntryFilterBar filters={filters} types={types} onChange={changeFilters} />
      <QueryState query={query}>
        {({ items, page, totalItems, totalPages }) => {
          if (items.length === 0 && page > 0) {
            // The last entry of the last page was deleted
            const lastPage = Math.max(totalPages - 1, 0)
            return <Navigate replace to={`?${writeFilters({ ...filters, page: lastPage })}`} />
          }
          if (items.length === 0) {
            return <EmptyState message="Nenhum lançamento encontrado com estes filtros." />
          }
          return (
            <>
              <EntryTable resource={resource} entries={items} onEdit={onEdit} onDelete={onDelete} />
              <footer className="mt-3 flex flex-wrap items-center justify-between gap-3 text-sm text-muted-foreground">
                <p>
                  {totalItems === 1 ? '1 lançamento' : `${totalItems} lançamentos`}. Clique em um
                  valor para mudá-lo.
                </p>
                {totalPages > 1 && (
                  <div className="flex items-center gap-3">
                    <Button
                      variant="outline"
                      size="sm"
                      disabled={page === 0}
                      onClick={() => changeFilters({ ...filters, page: page - 1 })}
                    >
                      Anterior
                    </Button>
                    <span>
                      Página {page + 1} de {totalPages}
                    </span>
                    <Button
                      variant="outline"
                      size="sm"
                      disabled={page >= totalPages - 1}
                      onClick={() => changeFilters({ ...filters, page: page + 1 })}
                    >
                      Próxima
                    </Button>
                  </div>
                )}
              </footer>
            </>
          )
        }}
      </QueryState>
    </>
  )
}
