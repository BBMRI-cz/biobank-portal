import { createBrowserRouter } from 'react-router'

import { LoggedInPage } from '@/app/logged-in/page'
import { signInCallbackPath, silentRenewPath } from '@/modules/auth/oidc'
import { RequireAdmin } from '@/components/auth/require-admin'
import { RequireAuth } from '@/components/auth/require-auth'
import { SilentRenewPage } from '@/app/silent-renew/page'
import { CollectionDetailPage } from '@/app/collections/[id]/page'
import { CollectionsPage } from '@/app/collections/page'
import { NewCollectionPage } from '@/app/collections/new/page'
import { env } from '@/modules/config'
import { DashboardPage } from '@/app/page'
import { AppShell } from '@/components/layout/app-shell'
import { NotFoundPage } from '@/app/not-found'
import { SettingsPage } from '@/app/admin/settings/page'

export const router = createBrowserRouter(
  [
    { path: signInCallbackPath, element: <LoggedInPage /> },
    { path: silentRenewPath, element: <SilentRenewPage /> },
    {
      element: <RequireAuth />,
      children: [
        {
          element: <AppShell />,
          children: [
            { index: true, element: <DashboardPage apiBaseUrl={env.apiBaseUrl} /> },
            { path: 'collections', element: <CollectionsPage apiBaseUrl={env.apiBaseUrl} /> },
            {
              path: 'collections/new',
              element: <NewCollectionPage apiBaseUrl={env.apiBaseUrl} />,
            },
            {
              path: 'collections/:id',
              element: <CollectionDetailPage apiBaseUrl={env.apiBaseUrl} />,
            },
            {
              path: 'admin',
              element: <RequireAdmin />,
              children: [
                { path: 'settings', element: <SettingsPage apiBaseUrl={env.apiBaseUrl} /> },
              ],
            },
            { path: '*', element: <NotFoundPage /> },
          ],
        },
      ],
    },
  ],
  { basename: import.meta.env.BASE_URL },
)
