import { MoonIcon, SunIcon } from 'lucide-react'
import { NavLink } from 'react-router'
import { NAVIGATION } from '@/components/layout/navigation'
import { Button } from '@/components/ui/button'
import { toggleTheme, useTheme } from '@/lib/theme'
import { cn } from '@/lib/utils'

interface SidebarContentProps {
  onNavigate?: () => void
}

/** Menu and theme button, used by the fixed sidebar and by the one that slides in on the phone. */
export function SidebarContent({ onNavigate }: SidebarContentProps) {
  const theme = useTheme()

  return (
    <div className="flex h-full flex-col gap-6 overflow-y-auto p-4">
      <p className="px-3 pt-2 text-lg font-semibold tracking-tight">Controle de Gastos</p>
      <nav aria-label="Menu principal" className="flex-1 space-y-6">
        {NAVIGATION.map((group, index) => (
          <div key={group.title ?? index}>
            {group.title && (
              <p className="mb-1 px-3 text-xs font-medium text-muted-foreground">{group.title}</p>
            )}
            <ul className="space-y-1">
              {group.items.map(({ label, path, icon: Icon }) => (
                <li key={path}>
                  <NavLink
                    to={path}
                    end
                    onClick={onNavigate}
                    className={({ isActive }) =>
                      cn(
                        'flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50',
                        isActive &&
                          'bg-primary text-primary-foreground hover:bg-primary hover:text-primary-foreground',
                      )
                    }
                  >
                    <Icon className="size-4 shrink-0" aria-hidden />
                    {label}
                  </NavLink>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </nav>
      <Button variant="outline" onClick={toggleTheme}>
        {theme === 'dark' ? <SunIcon aria-hidden /> : <MoonIcon aria-hidden />}
        {theme === 'dark' ? 'Usar modo claro' : 'Usar modo escuro'}
      </Button>
    </div>
  )
}
