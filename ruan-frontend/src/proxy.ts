import { NextResponse } from 'next/server'
import type { NextRequest } from 'next/server'

// 需要认证的路径
const protectedPaths = [
  '/dashboard',
  '/api-key',
  '/pm',
  '/system',
  '/dev',
  '/job',
  '/file',
  '/test',
]

// 公开路径（不需要认证）
const publicPaths = [
  '/login',
  '/register',
  '/activate',
  '/forgot-password',
  '/api/auth/login',
  '/api/auth/register',
]

export function proxy(request: NextRequest) {
  const { pathname } = request.nextUrl
  
  // 静态资源和API路由跳过检查
  if (
    pathname.startsWith('/_next') ||
    pathname.startsWith('/api') ||
    pathname.includes('.') ||
    pathname === '/favicon.ico'
  ) {
    return NextResponse.next()
  }
  
  // 检查是否是公开路径
  const isPublicPath = publicPaths.some(path => pathname.startsWith(path))
  if (isPublicPath) {
    return NextResponse.next()
  }
  
  // 检查是否是受保护的路径
  const isProtectedPath = protectedPaths.some(path => pathname.startsWith(path))
  if (!isProtectedPath) {
    return NextResponse.next()
  }
  
  // 检查token（从cookie或header中获取）
  // 注意：Edge 中间件只做「存在性」初筛，无法验签 JWT。
  // 真正的合法性由后端在每个 /api 接口上通过 Sa-Token 校验（见 src/lib/client.ts 的 401 处理）。
  const tokenFromCookie = request.cookies.get('token')?.value
  const tokenFromHeader = request.headers.get('authorization')?.replace('Bearer ', '')
  const token = (tokenFromCookie || tokenFromHeader)?.trim()
  
  // 如果没有token，重定向到登录页（伪造 token 会在后端 API 校验时被 401 拦截并清除）
  if (!token) {
    console.log('🔒 代理检测到无token，重定向到登录页:', pathname)
    const loginUrl = new URL('/login', request.url)
    loginUrl.searchParams.set('redirect', pathname)
    return NextResponse.redirect(loginUrl)
  }
  
  console.log('✅ 代理检测到token存在，允许访问:', pathname)
  return NextResponse.next()
}

export const config = {
  matcher: [
    /*
     * 匹配所有路径除了:
     * - api (API routes)
     * - _next/static (static files)
     * - _next/image (image optimization files)
     * - favicon.ico (favicon file)
     */
    '/((?!api|_next/static|_next/image|favicon.ico).*)',
  ],
}
