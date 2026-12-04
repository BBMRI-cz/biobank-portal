import { createBrowserRouter } from 'react-router'

import { env } from '@/config'
import { DashboardPage } from '@/dashboard/DashboardPage'
import { AppShell } from '@/layout/AppShell'
import { NotFoundPage } from './NotFoundPage'
import { SettingsPage } from './SettingsPage'

export const router = createBrowserRouter(
  [
    {
      element: <AppShell />,
      children: [
        { index: true, element: <DashboardPage apiBaseUrl={env.apiBaseUrl} /> },
        { path: 'admin/settings', element: <SettingsPage apiBaseUrl={env.apiBaseUrl} /> },
        { path: '*', element: <NotFoundPage /> },
      ],
    },
  ],
  { basename: import.meta.env.BASE_URL },
)
