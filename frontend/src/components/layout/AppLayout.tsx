import { MenuIcon } from 'lucide-react'
import { useState } from 'react'
import { Outlet } from 'react-router'
import { SidebarContent } from '@/components/layout/SidebarContent'
import { Button } from '@/components/ui/button'
import { Sheet, SheetContent, SheetTitle, SheetTrigger } from '@/components/ui/sheet'

/** Frame of every screen. <Outlet /> is where the screen of the current route is drawn. */
export function AppLayout() {
  const [isMenuOpen, setIsMenuOpen] = useState(false)

  return (
    <div className="min-h-dvh md:pl-64">
      <aside className="fixed inset-y-0 left-0 hidden w-64 border-r bg-card md:block">
        <SidebarContent />
      </aside>

      <div className="sticky top-0 z-30 flex items-center gap-2 border-b bg-card px-2 py-2 md:hidden">
        <Sheet open={isMenuOpen} onOpenChange={setIsMenuOpen}>
          <SheetTrigger asChild>
            <Button variant="ghost" size="icon-lg" aria-label="Abrir menu">
              <MenuIcon />
            </Button>
          </SheetTrigger>
          <SheetContent side="left" className="w-72 bg-card" aria-describedby={undefined}>
            <SheetTitle className="sr-only">Menu</SheetTitle>
            <SidebarContent onNavigate={() => setIsMenuOpen(false)} />
          </SheetContent>
        </Sheet>
        <span className="font-semibold">Controle de Gastos</span>
      </div>

      <main className="p-4 md:p-8">
        <Outlet />
      </main>
    </div>
  )
}
