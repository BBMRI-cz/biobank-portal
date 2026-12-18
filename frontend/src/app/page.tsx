import { Button, Content, ContentHeading, Small } from '@e-infra/design-system'
import { useIsFetching, useQueryClient } from '@tanstack/react-query'
import { RefreshCw } from 'lucide-react'

import { formatTime } from '@/lib/format'
import { statusQueryKey, useDirectoryStatusQuery } from '@/modules/directory/api'
import { IntegrationLevelCard } from '@/components/dashboard/integration-level-card'

export function DashboardPage({ apiBaseUrl }: { apiBaseUrl: string }) {
  const queryClient = useQueryClient()
  const directory = useDirectoryStatusQuery(apiBaseUrl)
  const refreshing = useIsFetching({ queryKey: statusQueryKey }) > 0
  const lastCheck = Math.max(directory.dataUpdatedAt, directory.errorUpdatedAt)

  return (
    <Content>
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="flex flex-col gap-1">
          <ContentHeading className="mb-0">Overview</ContentHeading>
          <Small aria-live="polite">
            {lastCheck > 0 ? (
              <>
                Status checked at{' '}
                <time dateTime={new Date(lastCheck).toISOString()}>
                  {formatTime(new Date(lastCheck))}
                </time>
              </>
            ) : (
              'Checking status…'
            )}
          </Small>
        </div>
        <Button
          variant="outline"
          disabled={refreshing}
          onClick={() => void queryClient.refetchQueries({ queryKey: statusQueryKey })}
        >
          <RefreshCw className={refreshing ? 'animate-spin' : undefined} aria-hidden />
          Refresh status
        </Button>
      </div>
      <div className="grid grid-cols-4 gap-4 md:grid-cols-8 md:gap-6 lg:grid-cols-12 lg:gap-8">
        <IntegrationLevelCard
          query={directory}
          className="col-span-4 md:col-span-8 lg:col-span-12"
        />
      </div>
    </Content>
  )
}
