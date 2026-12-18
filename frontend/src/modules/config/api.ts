import { useQuery } from '@tanstack/react-query'

import { fetchRuntimeConfig } from '@/modules/config/runtime-config'

export function useRuntimeConfigQuery(apiBaseUrl: string) {
  return useQuery({
    queryKey: ['config', apiBaseUrl],
    queryFn: () => fetchRuntimeConfig(apiBaseUrl),
    staleTime: Infinity,
  })
}
