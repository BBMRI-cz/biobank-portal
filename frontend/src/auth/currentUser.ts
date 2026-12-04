export type Role = 'BIOBANKER' | 'ADMIN'

export type CurrentUser = {
  name: string
  role: Role
}

// TODO: read the signed-in user and role from OIDC once sign-in is implemented.
export function useCurrentUser(): CurrentUser | null {
  return null
}

export function isAdmin(user: CurrentUser | null): boolean {
  return user?.role === 'ADMIN'
}
