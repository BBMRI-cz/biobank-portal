import { useEffect, useState } from 'react'
import { Alert, AlertDescription, AlertTitle, Button } from '@e-infra/design-system'
import { TriangleAlert } from 'lucide-react'
import { useNavigate } from 'react-router'

import { useAuth } from '@/modules/auth/context'
import { FullPageLoading } from '@/components/auth/full-page-status'
import { returnPath } from '@/modules/auth/oidc'

export function LoggedInPage() {
  const { completeSignIn } = useAuth()
  const navigate = useNavigate()
  const [error, setError] = useState<string>()

  useEffect(() => {
    let active = true
    completeSignIn()
      .then((user) => active && navigate(returnPath(user), { replace: true }))
      .catch((e: unknown) => {
        if (active) setError(e instanceof Error ? e.message : 'The sign-in could not finish.')
      })
    return () => {
      active = false
    }
  }, [completeSignIn, navigate])

  if (!error) {
    return <FullPageLoading>Completing sign-in…</FullPageLoading>
  }
  return (
    <main className="grid min-h-svh place-items-center bg-background px-4">
      <Alert variant="error" className="max-w-md">
        <TriangleAlert aria-hidden />
        <AlertTitle>Sign-in could not finish</AlertTitle>
        <AlertDescription className="flex flex-col items-start gap-3">
          <span>{error}</span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => navigate('/', { replace: true })}
          >
            Back to the portal
          </Button>
        </AlertDescription>
      </Alert>
    </main>
  )
}
