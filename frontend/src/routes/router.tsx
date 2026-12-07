import { createBrowserRouter } from 'react-router'

import { LoggedInPage } from '@/auth/LoggedInPage'
import { signInCallbackPath, silentRenewPath } from '@/auth/oidc'
import { RequireAdmin } from '@/auth/RequireAdmin'
import { RequireAuth } from '@/auth/RequireAuth'
import { SilentRenewPage } from '@/auth/SilentRenewPage'
import { env } from '@/config'
import { DashboardPage } from '@/dashboard/DashboardPage'
import { AppShell } from '@/layout/AppShell'
import { NotFoundPage } from './NotFoundPage'
import { SettingsPage } from './SettingsPage'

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
