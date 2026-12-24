import { useSyncExternalStore } from 'react'

/* Addresses are plain names: #plans, #plans-motor, #plan-motor-shield, #claim-2 */
const WITH_ARG = ['plans', 'plan', 'policy', 'claim', 'apply', 'customers', 'quote']
let after = ''
const read = () => decodeURIComponent(window.location.hash.slice(1)) || 'home'
const on = (f) => { window.addEventListener('hashchange', f); return () => window.removeEventListener('hashchange', f) }

export function useRoute() {
  const hash = useSyncExternalStore(on, read)
  const cut = hash.indexOf('-')
  const head = cut > 0 ? hash.slice(0, cut) : hash
  return cut > 0 && WITH_ARG.includes(head) ? { page: head, arg: hash.slice(cut + 1), hash } : { page: hash, arg: '', hash }
}
export function go(to, next) {
  if (next) after = next
  window.location.hash = to
}
/* Where to go after sign-in: the page that asked for it, or the home page */
export function takeNext() { const n = after; after = ''; return n }
export const hasNext = () => !!after
