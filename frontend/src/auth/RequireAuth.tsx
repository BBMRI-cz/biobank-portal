import { Outlet, useLocation } from 'react-router'

import { useAuth } from './authContext'
import { FullPageLoading } from './FullPageStatus'
import { SignInPage } from './SignInPage'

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
