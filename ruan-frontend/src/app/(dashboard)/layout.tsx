import { DashboardLayout } from '@/components/DashboardLayout'
import { RoutePermissionGuard } from '@/components/RoutePermissionGuard'

export default function Layout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <DashboardLayout>
      <RoutePermissionGuard>{children}</RoutePermissionGuard>
    </DashboardLayout>
  )
}