import {
  CirclePlus,
  CircleCheck,
  CircleMinus,
  PencilLine,
  TriangleAlert,
  type LucideIcon,
} from 'lucide-react'

import { type CollectionStatus } from '@/modules/collection/schema'

export const statusStyles: Record<
  CollectionStatus,
  { label: string; icon: LucideIcon; className: string }
> = {
  NEW: {
    label: 'Not published yet',
    icon: CirclePlus,
    className: 'bg-secondary-100 text-secondary-900',
  },
  SYNCED: {
    label: 'Same as published',
    icon: CircleCheck,
    className: 'bg-success-100 text-success-900',
  },
  EDITED: { label: 'Staging changes', icon: PencilLine, className: 'bg-info-100 text-info-900' },
  CONFLICT: {
    label: 'Published record changed',
    icon: TriangleAlert,
    className: 'bg-warning-100 text-warning-900',
  },
  REMOVED: {
    label: 'Not in Directory',
    icon: CircleMinus,
    className: 'bg-error-100 text-error-900',
  },
}

export function statusLabel(status: CollectionStatus) {
  return statusStyles[status].label
}
