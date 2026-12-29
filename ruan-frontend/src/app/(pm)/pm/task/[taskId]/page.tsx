import { redirect } from 'next/navigation'

/**
 * 任务独立详情页（配套 pm-linear-task-detail.html）单独排期；
 * 通知 targetUrl 暂指向 /pm/task/{taskId}，在详情页上线前重定向到项目工作区入口。
 */
export default function PmTaskDetailRoute() {
  redirect('/pm/project')
}
