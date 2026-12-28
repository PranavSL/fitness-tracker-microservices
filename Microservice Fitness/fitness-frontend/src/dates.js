// Days are handled as local ISO dates ("2026-12-28"), which is what the backend stores.
export const toIsoDate = (date) =>
  [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-')

export const today = () => toIsoDate(new Date())

export const addDays = (isoDate, days) => {
  const date = new Date(`${isoDate}T12:00`)
  date.setDate(date.getDate() + days)
  return toIsoDate(date)
}

export const dayLabel = (isoDate) => {
  if (isoDate === today()) return 'Today'
  if (isoDate === addDays(today(), -1)) return 'Yesterday'
  return new Date(`${isoDate}T12:00`).toLocaleDateString('en-GB', { weekday: 'short', day: 'numeric', month: 'long' })
}
