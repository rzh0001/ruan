import { redirect } from 'next/navigation'

/** 旧任务看板路由已合并到项目工作区任务列表，保留重定向兼容旧链接 */
export default function PmTaskRoute() {
  redirect('/pm/project')
}
