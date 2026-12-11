import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  /* config options here */
  reactCompiler: true,
  
  // 全局禁用缓存配置
  experimental: {
    staleTimes: {
      dynamic: 0,
      static: 30, // 最小值必须是30
    },
  },
  
  // 生产环境重定向测试路由
  async redirects() {
    if (process.env.NODE_ENV === 'production') {
      return [
        {
          source: '/test/:path*',
          destination: '/',
          permanent: false,
        },
      ]
    }
    return []
  },

  // API代理配置 - 解决跨域问题的最佳实践
  async rewrites() {
    return [
      {
        source: '/api/:path*',
        destination: `${process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080'}/api/:path*`,
      },
    ];
  },
  
  // 缓存策略：页面/API 禁用缓存，静态资源允许长缓存（避免全站无缓存导致每次重载重复下载 bundle）
  async headers() {
    const noStore = [
      { key: 'Cache-Control', value: 'no-cache, no-store, must-revalidate' },
      { key: 'Pragma', value: 'no-cache' },
      { key: 'Expires', value: '0' },
    ];
    return [
      {
        // HTML 页面保持不缓存；排除带内容哈希的静态资源和由下面专用规则处理的 /api
        source: '/((?!_next/static/|api/).*)',
        headers: noStore,
      },
      {
        source: '/_next/static/:path*',
        headers: [
          { key: 'Cache-Control', value: 'public, max-age=31536000, immutable' },
        ],
      },
      {
        // API 通过 rewrites 同源代理，无需 CORS（'*' + credentials 组合浏览器会拒绝）
        source: '/api/:path*',
        headers: noStore,
      },
    ];
  },
};

export default nextConfig;
