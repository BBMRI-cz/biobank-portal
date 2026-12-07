import { useEffect } from 'react'

import { useAuth } from './authContext'

export function SilentRenewPage() {
  const { completeSilentRenew } = useAuth()

  useEffect(() => {
    void completeSilentRenew().catch(() => undefined)
  }, [completeSilentRenew])

  return null
}
