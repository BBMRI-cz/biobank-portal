import { useState } from 'react'
import { Avatar, AvatarFallback, Button } from '@e-infra/design-system'
import { LogOut } from 'lucide-react'

import { roleLabel, useAuth, useCurrentUser } from '@/modules/auth/context'

function initials(name: string) {
  const parts = name.trim().split(/\s+/)
  const letters = parts.length > 1 ? [parts[0], parts.at(-1)] : [parts[0]]
  return letters
    .map((part) => part?.[0] ?? '')
    .join('')
    .toUpperCase()
}

export function UserMenu() {
  const { signOut } = useAuth()
  const user = useCurrentUser()
  const [signingOut, setSigningOut] = useState(false)

  if (!user) return null

  return (
    <div className="flex items-center gap-3">
      <Avatar aria-hidden>
        <AvatarFallback>{initials(user.username)}</AvatarFallback>
      </Avatar>
      <div className="hidden flex-col leading-tight md:flex">
        <span className="text-sm font-medium text-text">{user.username}</span>
        <span className="text-xs text-text-muted">{roleLabel(user)}</span>
      </div>
      <Button
        type="button"
        variant="ghost"
        size="sm"
        disabled={signingOut}
        onClick={() => {
          setSigningOut(true)
          void signOut().finally(() => setSigningOut(false))
        }}
      >
        <LogOut aria-hidden />
        Sign out
      </Button>
    </div>
  )
}
