import { Outlet, useLocation } from 'react-router'

import { useAuth } from '@/modules/auth/context'
import { FullPageLoading } from '@/components/auth/full-page-status'
import { SignInPage } from '@/components/auth/sign-in-page'

export function RequireAuth() {
  const auth = useAuth()
  const location = useLocation()

  if (auth.status === 'loading') {
    return <FullPageLoading>Signing in…</FullPageLoading>
  }
  if (auth.status === 'signedOut') {
    return (
      <SignInPage
        {...(auth.error && { error: auth.error })}
        onSignIn={() => auth.signIn(`${location.pathname}${location.search}`)}
      />
    )
  }
  return <Outlet />
}
