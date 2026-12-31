import type { RouteObject } from 'react-router'
import { AppLayout } from '@/components/layout/AppLayout'
import { ExpenseClassificationsPage } from '@/features/expense-classifications/ExpenseClassificationsPage'
import { ExpenseTypesPage } from '@/features/expense-types/ExpenseTypesPage'
import { ExpensesPage } from '@/features/expenses/ExpensesPage'
import { IncomeTypesPage } from '@/features/income-types/IncomeTypesPage'
import { IncomesPage } from '@/features/incomes/IncomesPage'
import { ReportPage } from '@/features/report/ReportPage'
import { NotFoundPage } from '@/routes/NotFoundPage'
import { UnexpectedErrorPage } from '@/routes/UnexpectedErrorPage'

/** Which screen answers each address. */
export const routes: RouteObject[] = [
  {
    element: <AppLayout />,
    errorElement: <UnexpectedErrorPage />,
    children: [
      { index: true, element: <ReportPage /> },
      { path: 'expenses', element: <ExpensesPage /> },
      { path: 'incomes', element: <IncomesPage /> },
      { path: 'expense-types', element: <ExpenseTypesPage /> },
      { path: 'expense-classifications', element: <ExpenseClassificationsPage /> },
      { path: 'income-types', element: <IncomeTypesPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
