import type { ComponentProps } from 'react'
import { Input } from '@/components/ui/input'
import { maskAmount } from '@/lib/money'

/** Field for money: formats the amount while it is typed. */
export function AmountInput({ onChange, ...props }: ComponentProps<typeof Input>) {
  return (
    <Input
      {...props}
      inputMode="numeric"
      autoComplete="off"
      onChange={(event) => {
        event.target.value = maskAmount(event.target.value)
        onChange?.(event)
      }}
    />
  )
}
