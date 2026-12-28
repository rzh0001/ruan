import { PmAppLayout } from '@/components/layout/PmAppLayout'
import { RoutePermissionGuard } from '@/components/RoutePermissionGuard'

export default function Layout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <PmAppLayout>
      <RoutePermissionGuard>{children}</RoutePermissionGuard>
    </PmAppLayout>
  )
}
