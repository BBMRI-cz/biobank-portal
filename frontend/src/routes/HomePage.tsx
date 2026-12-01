import { TriangleAlert } from 'lucide-react'
import { Link } from 'react-router'

import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { useConfig } from '@/config/configContext'

export function HomePage() {
  const { biobank } = useConfig()

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-col gap-1">
        <h1 className="text-2xl font-semibold tracking-tight">{biobank.name}</h1>
        <p className="font-mono text-sm text-muted-foreground">{biobank.directoryId}</p>
      </div>
      {biobank.directoryStatus === 'NOT_FOUND' && (
        <Alert variant="warning">
          <TriangleAlert aria-hidden />
          <AlertTitle>Biobank not found in the BBMRI-ERIC Directory</AlertTitle>
          <AlertDescription>
            No biobank with the ID {biobank.directoryId} exists in the Directory. Check the
            Directory ID in the{' '}
            <Link
              to="/settings"
              className="font-medium text-primary underline-offset-4 hover:underline"
            >
              settings
            </Link>
            .
          </AlertDescription>
        </Alert>
      )}
      <Card>
        <CardHeader>
          <CardTitle>Biobank Portal</CardTitle>
        </CardHeader>
        <CardContent>
          <p>Portal for managing sensitive data in BBMRI.cz biobanks.</p>
        </CardContent>
      </Card>
    </div>
  )
}
