import { createContext, useContext } from 'react'

import type { RuntimeConfig } from '@/modules/config/runtime-config'

export const ConfigContext = createContext<RuntimeConfig | null>(null)

export function useConfig(): RuntimeConfig {
  const config = useContext(ConfigContext)
  if (!config) {
    throw new Error('useConfig must be used inside <ConfigProvider>')
  }
  return config
}
