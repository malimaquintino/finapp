import {
  ArrowDownCircleIcon,
  ArrowUpCircleIcon,
  ListIcon,
  type LucideIcon,
  TableIcon,
  TagIcon,
} from 'lucide-react'

interface NavigationItem {
  label: string
  path: string
  icon: LucideIcon
}

interface NavigationGroup {
  title?: string
  items: NavigationItem[]
}

export const NAVIGATION: NavigationGroup[] = [
  {
    items: [
      { label: 'Relatório', path: '/', icon: TableIcon },
      { label: 'Gastos', path: '/expenses', icon: ArrowDownCircleIcon },
      { label: 'Receitas', path: '/incomes', icon: ArrowUpCircleIcon },
    ],
  },
  {
    title: 'Cadastros',
    items: [
      { label: 'Tipos de gasto', path: '/expense-types', icon: ListIcon },
      { label: 'Classificações de gasto', path: '/expense-classifications', icon: TagIcon },
      { label: 'Tipos de receita', path: '/income-types', icon: ListIcon },
    ],
  },
]
