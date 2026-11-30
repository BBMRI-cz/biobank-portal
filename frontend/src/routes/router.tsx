import { createBrowserRouter } from 'react-router'

import { env } from '@/config'
import { HomePage } from './HomePage'
import { NotFoundPage } from './NotFoundPage'
import { RootLayout } from './RootLayout'
import { SettingsPage } from './SettingsPage'

export const router = createBrowserRouter(
  [
    {
      element: <RootLayout />,
      children: [
        { index: true, element: <HomePage /> },
        { path: 'settings', element: <SettingsPage apiBaseUrl={env.apiBaseUrl} /> },
        { path: '*', element: <NotFoundPage /> },
      ],
    },
  ],
  { basename: import.meta.env.BASE_URL },
)
