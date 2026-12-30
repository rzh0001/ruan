import { redirect } from 'next/navigation'

export default async function PmProjectWorkspaceIndex({
  params,
}: {
  params: Promise<{ projectId: string }>
}) {
  const { projectId } = await params
  redirect(`/pm/project/${projectId}/overview`)
}
