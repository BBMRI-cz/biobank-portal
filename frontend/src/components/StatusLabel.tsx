import { Badge, cn } from '@e-infra/design-system'
import {
  CircleCheck,
  CircleDashed,
  CircleMinus,
  TriangleAlert,
  type LucideIcon,
} from 'lucide-react'

export type Status = 'done' | 'missing' | 'healthy' | 'unavailable' | 'disabled'

type StatusStyle = {
  label: string
  icon: LucideIcon
  className: string
}

const statusStyles: Record<Status, StatusStyle> = {
  done: { label: 'Done', icon: CircleCheck, className: 'bg-success-100 text-success-900' },
  missing: { label: 'Missing', icon: CircleDashed, className: 'bg-transparent text-text-muted' },
  healthy: { label: 'Healthy', icon: CircleCheck, className: 'bg-success-100 text-success-900' },
  unavailable: {
    label: 'Unavailable',
    icon: TriangleAlert,
    className: 'bg-error-100 text-error-900',
  },
  disabled: { label: 'Disabled', icon: CircleMinus, className: 'bg-transparent text-text-muted' },
}

type StatusLabelProps = {
  status: Status
  className?: string
}

export function StatusLabel({ status, className }: StatusLabelProps) {
  const { label, icon: Icon, className: statusClassName } = statusStyles[status]
  return (
    <Badge variant="outline" className={cn('gap-1.5', statusClassName, className)}>
      <Icon className="size-4" aria-hidden />
      {label}
    </Badge>
  )
}
