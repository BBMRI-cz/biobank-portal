import { useState } from 'react'
import {
  Alert,
  AlertDescription,
  AlertTitle,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
  Small,
} from '@e-infra/design-system'
import { LoaderCircle, LogIn, TriangleAlert } from 'lucide-react'

import { useConfig } from '@/modules/config/context'

type SignInPageProps = {
  error?: string
  onSignIn: () => Promise<void>
}

function providerHost(authority: string) {
  try {
    return new URL(authority).host
  } catch {
    return authority
  }
}

export function SignInPage({ error, onSignIn }: SignInPageProps) {
  const { biobank, oidc } = useConfig()
  const [redirecting, setRedirecting] = useState(false)
  const [signInError, setSignInError] = useState<string>()

  async function signIn() {
    setRedirecting(true)
    setSignInError(undefined)
    try {
      await onSignIn()
    } catch (e) {
      setRedirecting(false)
      setSignInError(e instanceof Error ? e.message : 'The sign-in could not start.')
    }
  }

  const message = signInError ?? error

  return (
    <main className="grid min-h-svh place-items-center bg-background px-4 py-8 md:px-6">
      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle>Biobank Portal</CardTitle>
          <CardDescription>{biobank.name}</CardDescription>
        </CardHeader>
        <CardContent className="flex flex-col gap-4">
          <p>Sign in with your institutional account to manage this biobank.</p>
          {message && (
            <Alert variant="error">
              <TriangleAlert aria-hidden />
              <AlertTitle>Sign-in failed</AlertTitle>
              <AlertDescription>{message}</AlertDescription>
            </Alert>
          )}
        </CardContent>
        <CardFooter className="flex flex-col items-stretch gap-2">
          <Button type="button" disabled={redirecting} onClick={() => void signIn()}>
            {redirecting ? (
              <LoaderCircle className="animate-spin" aria-hidden />
            ) : (
              <LogIn aria-hidden />
            )}
            {redirecting ? 'Redirecting…' : 'Sign in'}
          </Button>
          <Small className="text-center">
            You will be redirected to {providerHost(oidc.authority)}.
          </Small>
        </CardFooter>
      </Card>
    </main>
  )
}
