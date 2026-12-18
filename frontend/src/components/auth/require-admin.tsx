import { Content, ContentHeading, P } from '@e-infra/design-system'
import { Link, Outlet } from 'react-router'

import { inlineLinkClass } from '@/lib/format'
import { isAdmin, useCurrentUser } from '@/modules/auth/context'

export function RequireAdmin() {
  const user = useCurrentUser()

  if (!isAdmin(user)) {
    return (
      <Content>
        <ContentHeading>No access</ContentHeading>
        <P>This page is only for BBMRI.cz admins.</P>
        <Link to="/" className={inlineLinkClass}>
          Back to the dashboard
        </Link>
      </Content>
    )
  }
  return <Outlet />
}
