import { useEffect, useState } from 'react'

const MINUTE = 60_000

// True until the instant given. Never more than a minute, whatever the clock of the computer says
export function useCooldown(until: number): boolean {
  const [finished, setFinished] = useState(0)

  useEffect(() => {
    const wait = Math.min(Math.max(until - Date.now(), 0), MINUTE)
    const timer = setTimeout(() => {
      setFinished(until)
    }, wait)
    return () => {
      clearTimeout(timer)
    }
  }, [until])

  return until > 0 && finished !== until
}
