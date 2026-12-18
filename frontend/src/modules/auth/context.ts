import { createContext, useContext } from 'react'
import type { User } from 'oidc-client-ts'

import type { CurrentUser, Role } from '@/modules/auth/api'

export type AuthContextValue =
  | { status: 'loading' }
  | { status: 'signedOut'; error?: string }
  | {
      status: 'signedIn'
      user: CurrentUser
    }

export type AuthActions = {
  signIn: (returnTo: string) => Promise<void>
  signOut: () => Promise<void>
  completeSignIn: () => Promise<User>
  completeSilentRenew: () => Promise<void>
  authFetch: typeof fetch
}

export const AuthContext = createContext<(AuthContextValue & AuthActions) | null>(null)

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) {
    throw new Error('useAuth must be used inside <AuthProvider>')
  }
  return auth
}

export function useCurrentUser(): CurrentUser | null {
  const auth = useAuth()
  return auth.status === 'signedIn' ? auth.user : null
}

export function isAdmin(user: CurrentUser | null): boolean {
  return user?.roles.includes('ADMIN') ?? false
}

const roleLabels: Record<Role, string> = {
  ADMIN: 'BBMRI.cz admin',
  BIOBANKER: 'Biobanker',
}

export function roleLabel(user: CurrentUser): string {
  return roleLabels[isAdmin(user) ? 'ADMIN' : 'BIOBANKER']
}
