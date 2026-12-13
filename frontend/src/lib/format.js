// Display helpers. Currency can be changed with VITE_CURRENCY (for example USD).
const CURRENCY = import.meta.env.VITE_CURRENCY ?? 'INR'

const money = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: CURRENCY,
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

const dateTime = new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeStyle: 'short' })

export function formatMoney(value) {
  if (value === null || value === undefined || value === '') return '-'
  return money.format(Number(value))
}

export function formatDateTime(iso) {
  if (!iso) return '-'
  return dateTime.format(new Date(iso))
}

const pad = (n) => String(n).padStart(2, '0')

/** ISO instant -> "yyyy-MM-ddTHH:mm" in the user's time zone, as <input type="datetime-local"> expects. */
export function toLocalInputValue(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** "yyyy-MM-ddTHH:mm" typed in the user's time zone -> ISO instant the API expects. */
export function toInstantString(localValue) {
  if (!localValue) return ''
  return new Date(localValue).toISOString()
}
