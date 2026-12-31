export type ButtonVariant = 'primary' | 'highlight' | 'secondary' | 'danger' | 'danger-outline'

const variants: Record<ButtonVariant, string> = {
  primary: 'bg-navy text-cream',
  // docs/07: at most one highlight button per screen
  highlight: 'bg-orange text-navy',
  secondary: 'border border-line-strong text-navy',
  // Only for what cannot be undone
  danger: 'bg-danger text-white',
  'danger-outline': 'border border-error-line text-error',
}

// Also used by links that look like buttons
export function buttonClass(variant: ButtonVariant = 'primary'): string {
  return `inline-flex items-center justify-center gap-2 rounded-control px-4 py-2.5 text-body font-bold cursor-pointer disabled:cursor-not-allowed disabled:opacity-50 ${variants[variant]}`
}
