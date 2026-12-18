import { useEffect, useMemo, useState, type PropsWithChildren } from 'react'
import { useQuery } from '@tanstack/react-query'
import type { User } from 'oidc-client-ts'

import { useConfig } from '@/modules/config/context'
import { AuthContext, type AuthActions, type AuthContextValue } from '@/modules/auth/context'
import { completeSignIn, createUserManager, type SignInState } from '@/modules/auth/oidc'
import { fetchUserInfo } from '@/modules/auth/api'

type AuthProviderProps = PropsWithChildren<{
  apiBaseUrl: string
}>

export function AuthProvider({ apiBaseUrl, children }: AuthProviderProps) {
  const { oidc } = useConfig()
  const userManager = useMemo(
    () =>
      createUserManager({ authority: oidc.authority, clientId: oidc.clientId, scope: oidc.scope }),
    [oidc.authority, oidc.clientId, oidc.scope],
  )
  const [oidcUser, setOidcUser] = useState<User | null | undefined>(undefined)

  useEffect(() => {
    let active = true
    const signedIn = (user: User) => {
      if (active) setOidcUser(user)
    }
    const signedOut = () => {
      if (active) setOidcUser(null)
    }

    userManager
      .getUser()
      .then((user) => {
        if (!user) return null
        return user.expired ? userManager.signinSilent().catch(() => null) : user
      })
      .then((user) => {
        if (active) setOidcUser(user ?? null)
      })
      .catch(signedOut)

    userManager.events.addUserLoaded(signedIn)
    userManager.events.addUserUnloaded(signedOut)
    userManager.events.addUserSignedOut(signedOut)
    userManager.events.addAccessTokenExpired(signedOut)
    return () => {
      active = false
      userManager.events.removeUserLoaded(signedIn)
      userManager.events.removeUserUnloaded(signedOut)
      userManager.events.removeUserSignedOut(signedOut)
      userManager.events.removeAccessTokenExpired(signedOut)
      userManager.stopSilentRenew()
    }
  }, [userManager])

  const actions = useMemo<AuthActions>(() => {
    const authFetch: typeof fetch = async (input, init) => {
      const user = await userManager.getUser()
      const headers = new Headers(init?.headers)
      if (user && !user.expired) {
        headers.set('Authorization', `Bearer ${user.access_token}`)
      }
      const response = await fetch(input, { ...init, headers })
      if (response.status === 401 && user) {
        await userManager.removeUser()
      }
      return response
    }
    return {
      authFetch,
      signIn: (returnTo) =>
        userManager.signinRedirect({ state: { returnTo } satisfies SignInState }),
      signOut: async () => {
        try {
          await userManager.signoutRedirect()
        } catch {
          await userManager.removeUser()
        }
      },
      completeSignIn: () => completeSignIn(userManager),
      completeSilentRenew: () => userManager.signinSilentCallback(),
    }
  }, [userManager])

  const profile = useQuery({
    queryKey: ['userinfo', apiBaseUrl, oidcUser?.profile.sub],
    queryFn: () => fetchUserInfo(apiBaseUrl, actions.authFetch),
    enabled: Boolean(oidcUser) && window.self === window.top,
    staleTime: 60_000,
    retry: false,
  })

  let state: AuthContextValue
  if (oidcUser === null) {
    state = { status: 'signedOut' }
  } else if (oidcUser && profile.isError) {
    state = { status: 'signedOut', error: profile.error.message }
  } else if (oidcUser && profile.isSuccess) {
    state = { status: 'signedIn', user: profile.data }
  } else {
    state = { status: 'loading' }
  }

  return <AuthContext value={{ ...state, ...actions }}>{children}</AuthContext>
}
