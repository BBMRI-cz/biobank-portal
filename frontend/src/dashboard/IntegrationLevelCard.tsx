import {
  Badge,
  Card,
  CardAction,
  CardContent,
  CardHeader,
  CardTitle,
  Skeleton,
  Small,
  Strong,
} from '@e-infra/design-system'
import type { UseQueryResult } from '@tanstack/react-query'
import { Link } from 'react-router'

import { isAdmin, useCurrentUser } from '@/auth/authContext'
import { SectionError } from '@/components/SectionError'
import { StatusLabel } from '@/components/StatusLabel'
import { useConfig } from '@/config/configContext'
import { formatTime, inlineLinkClass } from '@/lib/format'
import type { DirectoryStatus } from './directoryApi'
import { integrationItems } from './integration'

type IntegrationLevelCardProps = {
  query: UseQueryResult<DirectoryStatus>
  className?: string
}

export function IntegrationLevelCard({ query, className }: IntegrationLevelCardProps) {
  const { biobank } = useConfig()
  const user = useCurrentUser()
  const items = query.data ? integrationItems(query.data, biobank.directoryId, isAdmin(user)) : []
  const done = items.filter((item) => item.done).length
  const checkedAt = query.data?.checkedAt

  return (
    <Card className={className}>
      <CardHeader>
        <CardTitle>Integration level</CardTitle>
        <CardAction>
          {query.isSuccess ? (
            <Badge variant="outline">
              {done} of {items.length} done
            </Badge>
          ) : (
            query.isPending && <Skeleton className="h-6 w-24" />
          )}
        </CardAction>
      </CardHeader>
      <CardContent>
        {query.isPending && (
          <div className="flex flex-col gap-2" aria-busy="true">
            <Skeleton className="h-5 w-48" />
            <Skeleton className="h-6 w-20" />
            <Skeleton className="h-4 w-64" />
          </div>
        )}
        {query.isError && (
          <SectionError
            title="Integration level could not be loaded"
            message={query.error.message}
            retrying={query.isFetching}
            onRetry={() => void query.refetch()}
          />
        )}
        {query.isSuccess && (
          <ul className="grid grid-cols-1 gap-6 md:grid-cols-3">
            {items.map((item) => (
              <li key={item.id} className="flex flex-col items-start gap-2">
                <Strong>{item.label}</Strong>
                <StatusLabel status={item.done ? 'done' : 'missing'} />
                <Small>
                  {item.hint}
                  {checkedAt && (
                    <>
                      {' '}
                      Checked at <time dateTime={checkedAt}>{formatTime(new Date(checkedAt))}</time>
                      .
                    </>
                  )}
                </Small>
                {item.next && (
                  <Link to={item.next.to} className={`text-sm ${inlineLinkClass}`}>
                    Next: {item.next.label}
                  </Link>
                )}
              </li>
            ))}
          </ul>
        )}
      </CardContent>
    </Card>
  )
}
