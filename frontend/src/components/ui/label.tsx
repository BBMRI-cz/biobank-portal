import type { ComponentProps } from 'react'

import { cn } from '@/lib/utils'

type LabelProps = ComponentProps<'label'> & { htmlFor: string }

export function Label({ className, htmlFor, ...props }: LabelProps) {
  return (
    <label
      htmlFor={htmlFor}
      className={cn('text-sm leading-none font-medium', className)}
      {...props}
    />
  )
}
