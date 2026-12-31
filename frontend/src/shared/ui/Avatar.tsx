type AvatarProps = {
  name: string
  // Only pictures served by GitHub are loaded; otherwise the initials
  src?: string | null
  size?: 'small' | 'large'
}

const sizes = { small: 'size-8 text-support', large: 'size-16 text-heading' }

// Initials, as in the prototype: "Ana Souza" gives "AS"
export function Avatar({ name, src, size = 'small' }: AvatarProps) {
  if (src?.startsWith('https://avatars.githubusercontent.com/')) {
    return <img src={src} alt="" referrerPolicy="no-referrer" className={`rounded-full ${sizes[size]}`} />
  }

  const words = name.trim().split(/\s+/)
  const initials = [words[0], words.length > 1 ? words.at(-1) : undefined]
    .map((word) => Array.from(word ?? '')[0] ?? '')
    .join('')
    .toUpperCase()

  return (
    <span
      aria-hidden="true"
      className={`flex shrink-0 items-center justify-center rounded-full bg-orange font-extrabold text-navy ${sizes[size]}`}
    >
      {initials}
    </span>
  )
}
