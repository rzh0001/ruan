import { DashboardLayout } from '@/modules/commons/components/DashboardLayout'

export default function Layout({
  children,
}: {
  children: React.ReactNode
}) {
  return <DashboardLayout>{children}</DashboardLayout>
}