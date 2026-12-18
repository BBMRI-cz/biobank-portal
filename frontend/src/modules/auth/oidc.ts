import { UserManager, WebStorageStateStore, type User } from 'oidc-client-ts'

import type { RuntimeConfig } from '@/modules/config/runtime-config'

export const signInCallbackPath = '/logged-in'
export const silentRenewPath = '/silent-renew'

export type SignInState = { returnTo: string }

function appUrl(path: string) {
  return new URL(`${import.meta.env.BASE_URL}${path.replace(/^\//, '')}`, window.location.origin)
    .href
}

export function createUserManager(oidc: RuntimeConfig['oidc']) {
  return new UserManager({
    authority: oidc.authority,
    client_id: oidc.clientId,
    scope: oidc.scope,
    response_type: 'code',
    redirect_uri: appUrl(signInCallbackPath),
    silent_redirect_uri: appUrl(silentRenewPath),
    post_logout_redirect_uri: appUrl('/'),
    automaticSilentRenew: true,
    loadUserInfo: true,
    monitorSession: false,
    userStore: new WebStorageStateStore({ store: window.localStorage }),
  })
}

const signInCallbacks = new Map<string, Promise<User>>()

export function completeSignIn(userManager: UserManager): Promise<User> {
  const url = window.location.href
  let callback = signInCallbacks.get(url)
  if (!callback) {
    callback = userManager.signinRedirectCallback(url)
    signInCallbacks.set(url, callback)
  }
  return callback
}

export function returnPath(user: User): string {
  const state = user.state as Partial<SignInState> | undefined
  return typeof state?.returnTo === 'string' && state.returnTo.startsWith('/')
    ? state.returnTo
    : '/'
}
