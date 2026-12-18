import { readEnv } from '@/modules/config/env'

export type { EnvConfig } from '@/modules/config/env'
export type { RuntimeConfig } from '@/modules/config/runtime-config'

export const env = readEnv(import.meta.env)
