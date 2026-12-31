import { z } from 'zod'

/** Name of a classification or type: required, without spaces around it. */
export function nameSchema(maxLength: number) {
  return z
    .string()
    .trim()
    .min(1, 'Informe o nome.')
    .max(maxLength, `Use no máximo ${maxLength} caracteres.`)
}
