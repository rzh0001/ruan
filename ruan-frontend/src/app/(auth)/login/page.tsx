import { LoginForm } from '@/modules/commons/components/LoginForm'

export default function LoginPage() {
  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50 py-12 px-4 sm:px-6 lg:px-8">
      <div className="max-w-md w-full space-y-8">
        <div>
          <h2 className="mt-6 text-center text-3xl font-extrabold text-gray-900">
            登录到 Ruan 系统
          </h2>
          <p className="mt-2 text-center text-sm text-gray-600">
            请输入您的账户信息
          </p>
        </div>
        <LoginForm />
      </div>
    </div>
  )
}