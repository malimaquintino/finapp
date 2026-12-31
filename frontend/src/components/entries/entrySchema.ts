import { z } from 'zod'
import { MAX_YEAR, MIN_YEAR, toParts } from '@/lib/date'
import { parseAmount } from '@/lib/money'

export const MIN_RECURRENCE = 2
export const MAX_RECURRENCE = 60
export const DEFAULT_RECURRENCE = '12'

const MAX_AMOUNT = 9_999_999_999_999.99

export function isValidRecurrence(count: number): boolean {
  return Number.isInteger(count) && count >= MIN_RECURRENCE && count <= MAX_RECURRENCE
}

export function isValidEntryDate(isoDate: string): boolean {
  const { year } = toParts(isoDate)
  return /^\d{4}-\d{2}-\d{2}$/.test(isoDate) && year >= MIN_YEAR && year <= MAX_YEAR
}

/** Receives the text that was typed and gives the number. */
export const amountSchema = z.string().transform((text, context) => {
  const amount = parseAmount(text)
  if (amount === null) {
    context.addIssue({
      code: 'custom',
      message: text.trim() === '' ? 'Informe o valor.' : 'Use o formato 1.234,56.',
    })
    return z.NEVER
  }
  if (amount <= 0 || amount > MAX_AMOUNT) {
    context.addIssue({
      code: 'custom',
      message: amount <= 0 ? 'O valor deve ser maior que zero.' : 'O valor é alto demais.',
    })
    return z.NEVER
  }
  return amount
})

export const entrySchema = z.object({
  typeId: z.string().min(1, 'Escolha o tipo.').transform(Number),
  amount: amountSchema,
  entryDate: z
    .string()
    .min(1, 'Informe a data.')
    .refine(
      (date) => date === '' || isValidEntryDate(date),
      `O ano deve ficar entre ${MIN_YEAR} e ${MAX_YEAR}.`,
    ),
  description: z
    .string()
    .trim()
    .max(255, 'Use no máximo 255 caracteres.')
    .transform((text) => (text === '' ? null : text)),
  isRecurring: z.boolean(),
  recurrenceCount: z
    .string()
    .transform(Number)
    .refine(isValidRecurrence, `Informe de ${MIN_RECURRENCE} a ${MAX_RECURRENCE} vezes.`),
})
