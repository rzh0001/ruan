export default function TestLayoutPage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold text-gray-900">布局测试页面</h1>
        <p className="text-gray-600">这个页面用于测试布局是否正确</p>
      </div>

      <div className="bg-white p-6 rounded-lg shadow">
        <h2 className="text-xl font-semibold mb-4">测试内容</h2>
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          <div className="bg-blue-50 p-4 rounded">
            <h3 className="font-medium text-blue-900">测试卡片 1</h3>
            <p className="text-blue-700">这是第一个测试卡片</p>
          </div>
          <div className="bg-green-50 p-4 rounded">
            <h3 className="font-medium text-green-900">测试卡片 2</h3>
            <p className="text-green-700">这是第二个测试卡片</p>
          </div>
          <div className="bg-purple-50 p-4 rounded">
            <h3 className="font-medium text-purple-900">测试卡片 3</h3>
            <p className="text-purple-700">这是第三个测试卡片</p>
          </div>
        </div>
      </div>

      <div className="bg-white p-6 rounded-lg shadow">
        <h2 className="text-xl font-semibold mb-4">布局检查清单</h2>
        <ul className="space-y-2">
          <li className="flex items-center">
            <span className="w-4 h-4 bg-green-500 rounded-full mr-3"></span>
            侧边栏应该固定在左侧
          </li>
          <li className="flex items-center">
            <span className="w-4 h-4 bg-green-500 rounded-full mr-3"></span>
            主内容区域应该在侧边栏右侧
          </li>
          <li className="flex items-center">
            <span className="w-4 h-4 bg-green-500 rounded-full mr-3"></span>
            顶部导航栏应该在主内容区域上方
          </li>
          <li className="flex items-center">
            <span className="w-4 h-4 bg-green-500 rounded-full mr-3"></span>
            内容应该可以正常滚动
          </li>
          <li className="flex items-center">
            <span className="w-4 h-4 bg-green-500 rounded-full mr-3"></span>
            响应式设计在移动端正常工作
          </li>
        </ul>
      </div>
    </div>
  )
}