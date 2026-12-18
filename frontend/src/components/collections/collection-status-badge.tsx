import { Badge, cn } from '@e-infra/design-system'
import { CircleMinus } from 'lucide-react'

import { statusStyles } from '@/modules/collection/status'
import { type CollectionStatus } from '@/modules/collection/schema'

export function CollectionStatusBadge({
  status,
  className,
}: {
  status: CollectionStatus
  className?: string
}) {
  const { label, icon: Icon, className: statusClassName } = statusStyles[status]
  return (
    <Badge variant="outline" className={cn('gap-1.5', statusClassName, className)}>
      <Icon className="size-4" aria-hidden />
      {label}
    </Badge>
  )
}

export function WithdrawnBadge() {
  return (
    <Badge variant="outline" className="gap-1.5 bg-transparent text-text-muted">
      <CircleMinus className="size-4" aria-hidden />
      Withdrawn
    </Badge>
  )
}
