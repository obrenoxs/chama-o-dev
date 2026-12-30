const icon = {
  viewBox: '0 0 24 24',
  fill: 'none',
  stroke: 'currentColor',
  strokeWidth: 2,
  strokeLinecap: 'round',
  strokeLinejoin: 'round',
  'aria-hidden': true,
} as const

export function WarningIcon({ className = 'size-5' }: { className?: string }) {
  return (
    <svg {...icon} className={className}>
      <path d="M12 3 2 20h20L12 3Z M12 10v4 M12 17.5h.01" />
    </svg>
  )
}

export function SearchIcon({ className = 'size-7' }: { className?: string }) {
  return (
    <svg {...icon} className={className}>
      <path d="M10.5 3a7.5 7.5 0 1 0 0 15 7.5 7.5 0 0 0 0-15Z M16 16l5 5" />
    </svg>
  )
}
