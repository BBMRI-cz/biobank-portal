import type { ReactNode } from 'react'
import { LoaderCircle } from 'lucide-react'

export function FullPageLoading({ children }: { children: ReactNode }) {
  return (
    <output className="grid min-h-svh place-items-center bg-background text-text-muted">
      <span className="flex items-center gap-2">
        <LoaderCircle className="size-5 animate-spin" aria-hidden />
        {children}
      </span>
    </output>
  )
}
