import { Alert, AlertDescription, AlertTitle, Button } from '@e-infra/design-system'
import { TriangleAlert } from 'lucide-react'

type SectionErrorProps = {
  title: string
  message: string
  retrying: boolean
  onRetry: () => void
}

export function SectionError({ title, message, retrying, onRetry }: SectionErrorProps) {
  return (
    <Alert variant="error">
      <TriangleAlert aria-hidden />
      <AlertTitle>{title}</AlertTitle>
      <AlertDescription className="flex flex-col items-start gap-3">
        <span>{message}</span>
        <Button type="button" variant="outline" size="sm" disabled={retrying} onClick={onRetry}>
          Try again
        </Button>
      </AlertDescription>
    </Alert>
  )
}
