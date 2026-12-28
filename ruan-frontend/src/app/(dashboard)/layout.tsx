import { AppLayout } from '@/components/layout/AppLayout'
import { RoutePermissionGuard } from '@/components/RoutePermissionGuard'

export default function Layout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <AppLayout>
      <RoutePermissionGuard>{children}</RoutePermissionGuard>
    </AppLayout>
  )
}
