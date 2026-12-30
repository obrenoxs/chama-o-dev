// Decorative: the screen that uses it announces the loading state
export function Skeleton({ className = '' }: { className?: string }) {
  return <div aria-hidden="true" className={`animate-pulse rounded-card bg-sand motion-reduce:animate-none ${className}`} />
}
