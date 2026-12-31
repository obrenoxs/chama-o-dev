const moment = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
})
const relative = new Intl.RelativeTimeFormat('pt-BR', { numeric: 'always', style: 'short' })

// "10/12, 15:30"
export function formatMoment(instant: string): string {
  return moment.format(new Date(instant))
}

// "há 2 min"
export function formatElapsed(instant: string, now = Date.now()): string {
  const minutes = Math.max(0, Math.floor((now - Date.parse(instant)) / 60_000))
  if (minutes < 1) {
    return 'agora'
  }
  if (minutes < 60) {
    return relative.format(-minutes, 'minute')
  }
  const hours = Math.floor(minutes / 60)
  return hours < 24 ? relative.format(-hours, 'hour') : relative.format(-Math.floor(hours / 24), 'day')
}
