/** Everything the screens of expenses and incomes say differently. */
export interface EntryTexts {
  title: string
  description: string
  newLabel: string
  editLabel: string
  typePath: string
  noTypes: string
  createdOne: (date: string) => string
  createdMany: (count: number) => string
  updated: string
  deleted: string
  deleteTitle: string
}
