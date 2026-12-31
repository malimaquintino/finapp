import { CheckIcon, ChevronDownIcon } from 'lucide-react'
import { type KeyboardEvent, type Ref, useId, useState } from 'react'
import { Input } from '@/components/ui/input'
import { cn } from '@/lib/utils'

interface SearchOption {
  id: number
  name: string
}

interface SearchSelectProps {
  id: string
  'aria-invalid': boolean
  'aria-describedby': string | undefined
  ref: Ref<HTMLInputElement>
  options: SearchOption[]
  /** Id of the chosen option as text, or empty. */
  value: string
  onChange: (value: string) => void
  placeholder: string
}

/** Ignores case and accents, so that "agua" finds "Água". */
function normalize(text: string): string {
  return text
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()
    .trim()
}

/** Select with search. It only filters the options it received: nothing is requested from the backend. */
export function SearchSelect({ options, value, onChange, ...inputProps }: SearchSelectProps) {
  const listId = useId()
  const [isOpen, setIsOpen] = useState(false)
  /** What was typed, or null while the field shows the chosen option. */
  const [search, setSearch] = useState<string | null>(null)
  const [activeIndex, setActiveIndex] = useState(0)

  const selectedIndex = options.findIndex(({ id }) => String(id) === value)
  const matches = options.filter(({ name }) => normalize(name).includes(normalize(search ?? '')))

  function open() {
    if (!isOpen) {
      setIsOpen(true)
      setActiveIndex(Math.max(selectedIndex, 0))
    }
  }

  /** Without a choice, the field goes back to the option it had. */
  function close() {
    setIsOpen(false)
    setSearch(null)
  }

  function choose(option: SearchOption) {
    onChange(String(option.id))
    close()
  }

  function handleKeyDown(event: KeyboardEvent) {
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault()
      if (!isOpen) {
        open()
      } else if (matches.length > 0) {
        const step = event.key === 'ArrowDown' ? 1 : -1
        setActiveIndex((activeIndex + step + matches.length) % matches.length)
      }
    } else if (event.key === 'Enter' && isOpen) {
      // Chooses the option instead of sending the form
      event.preventDefault()
      if (matches.length > 0) {
        choose(matches[activeIndex])
      }
    } else if (event.key === 'Tab' && search?.trim() && matches.length > 0) {
      choose(matches[activeIndex])
    } else if (event.key === 'Escape') {
      close()
    }
  }

  return (
    <div className="relative">
      <Input
        {...inputProps}
        role="combobox"
        aria-expanded={isOpen}
        aria-controls={listId}
        aria-autocomplete="list"
        aria-activedescendant={
          isOpen && matches.length > 0 ? `${listId}-${matches[activeIndex].id}` : undefined
        }
        autoComplete="off"
        className="pr-9"
        value={search ?? options[selectedIndex]?.name ?? ''}
        onChange={({ target }) => {
          setSearch(target.value)
          setActiveIndex(0)
          setIsOpen(true)
        }}
        onClick={({ currentTarget }) => {
          if (!isOpen) {
            // Typing replaces the name of the current option
            currentTarget.select()
            open()
          }
        }}
        onKeyDown={handleKeyDown}
        onBlur={close}
      />
      <ChevronDownIcon
        className="pointer-events-none absolute top-1/2 right-3 size-4 -translate-y-1/2 text-muted-foreground"
        aria-hidden
      />
      {isOpen && (
        <div
          // Keeps the focus in the field, which would close the list before the click
          onMouseDown={(event) => event.preventDefault()}
          className="absolute inset-x-0 top-full z-10 mt-1 max-h-52 overflow-y-auto rounded-md border bg-popover p-1 text-sm text-popover-foreground shadow-lg"
        >
          <ul id={listId} role="listbox" aria-label="Opções">
            {matches.map((option, index) => (
              <li
                key={option.id}
                id={`${listId}-${option.id}`}
                ref={
                  index === activeIndex
                    ? (element) => element?.scrollIntoView({ block: 'nearest' })
                    : undefined
                }
                role="option"
                aria-selected={String(option.id) === value}
                onMouseMove={() => setActiveIndex(index)}
                onClick={() => choose(option)}
                className={cn(
                  'flex cursor-pointer items-center justify-between gap-2 rounded-sm px-2 py-2 [overflow-wrap:anywhere]',
                  index === activeIndex && 'bg-accent text-accent-foreground',
                )}
              >
                {option.name}
                {String(option.id) === value && <CheckIcon className="size-4 shrink-0" aria-hidden />}
              </li>
            ))}
          </ul>
          {matches.length === 0 && (
            <p role="status" className="px-2 py-2 text-muted-foreground">
              Nenhuma opção encontrada.
            </p>
          )}
        </div>
      )}
    </div>
  )
}
