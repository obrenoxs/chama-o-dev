export function ticketCode(id: number): string {
  return `#${String(id).padStart(3, '0')}`
}
