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

export function LockIcon({ className = 'size-7' }: { className?: string }) {
  return (
    <svg {...icon} className={className}>
      <path d="M5 11h14a1 1 0 0 1 1 1v8a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1Z M8 11V7a4 4 0 0 1 8 0v4 M12 16h.01" />
    </svg>
  )
}

export function GitHubIcon({ className = 'size-4' }: { className?: string }) {
  return (
    <svg {...icon} className={className}>
      <path d="M9 19c-4.5 1.4-4.5-2.3-6-2.8 M15 22v-3.5c0-1 .1-1.4-.5-2 2.800-.3 5.5-1.400 5.5-6a4.600 4.600 0 0 0-1.3-3.2 4.200 4.200 0 0 0-.1-3.2s-1.100-.3-3.5 1.300a12 12 0 0 0-6.200 0C6.500 3.800 5.400 4.100 5.400 4.100a4.200 4.200 0 0 0-.1 3.2A4.600 4.600 0 0 0 4 10.500c0 4.600 2.7 5.700 5.500 6-.6.600-.6 1.200-.5 2V22" />
    </svg>
  )
}
