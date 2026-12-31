import { describe, expect, it } from 'vitest'
import { amountSchema } from '@/components/entries/entrySchema'

describe('amountSchema', () => {
  it('should reject zero', () => {
    const result = amountSchema.safeParse('0,00')

    expect(result.error?.issues[0].message).toBe('O valor deve ser maior que zero.')
  })
})
