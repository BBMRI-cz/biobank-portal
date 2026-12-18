import { useState } from 'react'
import {
  Button,
  Header,
  HeaderContent,
  HeaderLeft,
  HeaderRight,
  Muted,
  Separator,
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
  SheetTrigger,
  Sidebar,
  SidebarContent,
  SidebarFooter,
} from '@e-infra/design-system'
import { Menu } from 'lucide-react'
import { Link, Outlet } from 'react-router'

import { useConfig } from '@/modules/config/context'
import { AppNav } from '@/components/layout/app-nav'
import { UserMenu } from '@/components/layout/user-menu'

const version = `v${__APP_VERSION__}`

export function AppShell() {
  const { biobank } = useConfig()
  const [menuOpen, setMenuOpen] = useState(false)

  return (
    <div className="min-h-screen bg-background text-text">
      <a
        href="#main"
        className="sr-only rounded-md bg-primary px-4 py-2 text-primary-foreground focus:not-sr-only focus:fixed focus:top-2 focus:left-2 focus:z-[60]"
      >
        Skip to content
      </a>
      <Header>
        <HeaderContent container={false} className="w-full">
          <HeaderLeft className="min-w-0 gap-3">
            <Sheet open={menuOpen} onOpenChange={setMenuOpen}>
              <SheetTrigger asChild>
                <Button variant="ghost" size="icon" className="lg:hidden" aria-label="Open menu">
                  <Menu aria-hidden />
                </Button>
              </SheetTrigger>
              <SheetContent side="left" className="p-6">
                <SheetHeader className="p-0">
                  <SheetTitle>Biobank Portal</SheetTitle>
                  <SheetDescription>{biobank.name}</SheetDescription>
                </SheetHeader>
                <AppNav onNavigate={() => setMenuOpen(false)} />
                <Muted className="mt-auto">{version}</Muted>
              </SheetContent>
            </Sheet>
            <Link
              to="/"
              className="flex shrink-0 items-center gap-2 font-heading text-lg font-semibold text-text-heading"
            >
              <img src={`${import.meta.env.BASE_URL}favicon.ico`} alt="" className="size-6" />
              Biobank Portal
            </Link>
            <Separator orientation="vertical" className="hidden h-6 md:block" />
            <span className="hidden truncate text-text-muted md:block">{biobank.name}</span>
          </HeaderLeft>
          <HeaderRight>
            <UserMenu />
          </HeaderRight>
        </HeaderContent>
      </Header>
      <div className="flex">
        <Sidebar className="hidden lg:flex">
          <SidebarContent>
            <AppNav />
          </SidebarContent>
          <SidebarFooter>
            <Muted>Biobank Portal {version}</Muted>
          </SidebarFooter>
        </Sidebar>
        <main id="main" tabIndex={-1} className="min-w-0 flex-1 bg-background outline-hidden">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
