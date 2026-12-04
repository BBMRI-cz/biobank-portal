import { Content, ContentHeading, P } from '@e-infra/design-system'
import { Link } from 'react-router'

import { inlineLinkClass } from '@/lib/format'

export function NotFoundPage() {
  return (
    <Content>
      <ContentHeading>Page not found</ContentHeading>
      <P>The page you are looking for does not exist.</P>
      <Link to="/" className={inlineLinkClass}>
        Back to the dashboard
      </Link>
    </Content>
  )
}
