// Initials, as in the prototype: "Ana Souza" gives "AS"
export function Avatar({ name }: { name: string }) {
  const words = name.trim().split(/\s+/)
  const initials = [words[0], words.length > 1 ? words.at(-1) : undefined]
    .map((word) => Array.from(word ?? '')[0] ?? '')
    .join('')
    .toUpperCase()

  return (
    <span
      aria-hidden="true"
      className="flex size-8 items-center justify-center rounded-full bg-orange text-support font-extrabold text-navy"
    >
      {initials}
    </span>
  )
}
