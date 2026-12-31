import { useSyncExternalStore } from 'react'

/** Short confirmation shown at the corner of the screen. Only the last one is kept. */
interface ToastMessage {
  id: number
  text: string
}

let current: ToastMessage | null = null
const listeners = new Set<() => void>()

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

export function showToast(text: string) {
  current = { id: (current?.id ?? 0) + 1, text }
  listeners.forEach((listener) => listener())
}

export function useToastMessage(): ToastMessage | null {
  return useSyncExternalStore(subscribe, () => current)
}
