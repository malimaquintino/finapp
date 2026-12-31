import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { ApiError } from '@/lib/api'

/** Shows an error of the backend in the form: next to the field when it is known, or above the buttons. */
export function showApiError<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fields: Path<T>[],
) {
  if (!(error instanceof ApiError)) {
    setError('root', { message: 'Ocorreu um erro inesperado.' })
    return
  }
  const known = error.fieldErrors.filter(({ field }) => fields.some((name) => name === field))
  known.forEach(({ field, message }) => setError(field as Path<T>, { message }))
  if (known.length === 0) {
    setError('root', { message: error.message })
  }
}
