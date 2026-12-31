const day = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit' })

// "05/12", in the time zone of the browser
export function formatDay(instant: string): string {
  return day.format(new Date(instant))
}
