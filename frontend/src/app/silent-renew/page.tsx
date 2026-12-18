import { useEffect } from 'react'

import { useAuth } from '@/modules/auth/context'

export function SilentRenewPage() {
  const { completeSilentRenew } = useAuth()

  useEffect(() => {
    void completeSilentRenew().catch(() => undefined)
  }, [completeSilentRenew])

  return null
}
