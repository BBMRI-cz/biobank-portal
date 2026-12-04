import { Badge, CollapsibleGroup, NavItem } from '@e-infra/design-system'
import {
  Boxes,
  Database,
  LayoutDashboard,
  Server,
  Settings,
  Sparkles,
  type LucideIcon,
} from 'lucide-react'
import { NavLink, useLocation } from 'react-router'

import { isAdmin, useCurrentUser } from '@/auth/currentUser'

type NavEntry = {
  to: string
  label: string
  icon: LucideIcon
  badge?: string
}

const mainEntries: NavEntry[] = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/collections', label: 'Collections', icon: Boxes },
  { to: '/datasets', label: 'Datasets', icon: Database },
  { to: '/services', label: 'Services', icon: Server },
  { to: '/assistant', label: 'AI assistant', icon: Sparkles, badge: 'Preview' },
]

const adminEntries: NavEntry[] = [
  { to: '/admin/settings', label: 'Settings', icon: Settings, badge: 'Admin only' },
]

function isActivePath(pathname: string, to: string) {
  return to === '/' ? pathname === '/' : pathname === to || pathname.startsWith(`${to}/`)
}

type AppNavProps = {
  onNavigate?: () => void
}

export function AppNav({ onNavigate }: AppNavProps) {
  const { pathname } = useLocation()
  const user = useCurrentUser()

  const renderEntries = (entries: NavEntry[]) => (
    <ul className="flex flex-col gap-1">
      {entries.map(({ to, label, icon: Icon, badge }) => {
        const active = isActivePath(pathname, to)
        return (
          <li key={to}>
            <NavItem asChild isActive={active}>
              <NavLink
                to={to}
                end={to === '/'}
                onClick={onNavigate}
                className="flex items-center gap-2"
              >
                <Icon className="size-4 shrink-0" aria-hidden />
                <span className="flex-1">{label}</span>
                {badge && (
                  <Badge variant="outline" className="text-xs">
                    {badge}
                  </Badge>
                )}
              </NavLink>
            </NavItem>
          </li>
        )
      })}
    </ul>
  )

  return (
    <nav aria-label="Main" className="flex flex-col gap-6">
      {renderEntries(mainEntries)}
      {isAdmin(user) && (
        <CollapsibleGroup title="Administration" defaultOpen>
          {renderEntries(adminEntries)}
        </CollapsibleGroup>
      )}
    </nav>
  )
}
