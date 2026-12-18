import { z } from 'zod'

export const roleSchema = z.enum(['BIOBANKER', 'ADMIN'])

export const userInfoSchema = z.object({
  username: z.string(),
  roles: z.array(roleSchema),
})

export type Role = z.infer<typeof roleSchema>
export type CurrentUser = z.infer<typeof userInfoSchema>

export class UserInfoError extends Error {
  readonly status: number

  constructor(message: string, status: number) {
    super(message)
    this.name = 'UserInfoError'
    this.status = status
  }
}

export async function fetchUserInfo(
  apiBaseUrl: string,
  fetchFn: typeof fetch,
): Promise<CurrentUser> {
  const response = await fetchFn(`${apiBaseUrl}/userinfo`, {
    headers: { Accept: 'application/json' },
  })
  if (!response.ok) {
    throw new UserInfoError(
      `Your account could not be loaded: HTTP ${response.status}`,
      response.status,
    )
  }
  const result = userInfoSchema.safeParse(await response.json())
  if (!result.success) {
    throw new UserInfoError('The backend returned an invalid account.', response.status)
  }
  return result.data
}
