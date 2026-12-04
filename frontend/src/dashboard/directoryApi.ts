import { useQuery } from '@tanstack/react-query'
import { z } from 'zod'

export const directoryStatusSchema = z.object({
  status: z.enum(['FOUND', 'NOT_FOUND', 'UNVERIFIED']),
  checkedAt: z.iso.datetime({ offset: true }).nullable(),
})

export type DirectoryStatus = z.infer<typeof directoryStatusSchema>

export const statusQueryKey = ['status'] as const

export async function fetchDirectoryStatus(
  apiBaseUrl: string,
  fetchFn: typeof fetch = fetch,
): Promise<DirectoryStatus> {
  const response = await fetchFn(`${apiBaseUrl}/directory/status`, {
    headers: { Accept: 'application/json' },
  })
  if (!response.ok) {
    throw new Error(`The Directory status could not be loaded: HTTP ${response.status}`)
  }
  const result = directoryStatusSchema.safeParse(await response.json())
  if (!result.success) {
    throw new Error('The backend returned an invalid Directory status.')
  }
  return result.data
}

export function useDirectoryStatusQuery(apiBaseUrl: string) {
  return useQuery({
    queryKey: [...statusQueryKey, 'directory', apiBaseUrl],
    queryFn: () => fetchDirectoryStatus(apiBaseUrl),
  })
}
