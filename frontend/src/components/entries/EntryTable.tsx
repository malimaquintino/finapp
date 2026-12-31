import { PencilIcon, Trash2Icon } from 'lucide-react'
import { EntryAmount } from '@/components/entries/EntryAmount'
import type { Entry, EntryResource } from '@/components/entries/entryApi'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { formatDate, today } from '@/lib/date'
import { cn } from '@/lib/utils'

interface EntryTableProps {
  resource: EntryResource
  entries: Entry[]
  onEdit: (entry: Entry) => void
  onDelete: (entry: Entry) => void
}

export function EntryTable({ resource, entries, onEdit, onDelete }: EntryTableProps) {
  const currentDate = today()

  return (
    <div className="rounded-lg border bg-card">
      <Table>
        <TableHeader>
          <TableRow className="hover:bg-transparent">
            <TableHead className="hidden pl-4 sm:table-cell">Data</TableHead>
            <TableHead className="pl-4 sm:pl-2">Tipo</TableHead>
            <TableHead className="text-right">Valor</TableHead>
            <TableHead>
              <span className="sr-only">Ações</span>
            </TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {entries.map((entry) => {
            // Text comparison is enough: the format yyyy-mm-dd sorts by date
            const isFuture = entry.entryDate > currentDate
            const date = (
              <span className="flex items-center gap-2 text-muted-foreground tabular-nums">
                {formatDate(entry.entryDate)}
                {isFuture && <Badge variant="outline">Futuro</Badge>}
              </span>
            )
            return (
              <TableRow key={entry.id} className={cn(isFuture && 'bg-muted/60')}>
                <TableCell className="hidden w-44 pl-4 sm:table-cell">{date}</TableCell>
                <TableCell className="pl-4 whitespace-normal sm:pl-2">
                  <p className="font-medium break-words">{entry.typeName}</p>
                  {entry.description && (
                    <p className="text-muted-foreground [overflow-wrap:anywhere]">
                      {entry.description}
                    </p>
                  )}
                  <div className="mt-0.5 sm:hidden">{date}</div>
                </TableCell>
                <TableCell className="text-right">
                  <EntryAmount resource={resource} entry={entry} />
                </TableCell>
                <TableCell className="w-0 pr-3 text-right">
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    title="Editar"
                    aria-label={`Editar ${entry.typeName} de ${formatDate(entry.entryDate)}`}
                    onClick={() => onEdit(entry)}
                  >
                    <PencilIcon />
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    title="Excluir"
                    aria-label={`Excluir ${entry.typeName} de ${formatDate(entry.entryDate)}`}
                    onClick={() => onDelete(entry)}
                  >
                    <Trash2Icon />
                  </Button>
                </TableCell>
              </TableRow>
            )
          })}
        </TableBody>
      </Table>
    </div>
  )
}
