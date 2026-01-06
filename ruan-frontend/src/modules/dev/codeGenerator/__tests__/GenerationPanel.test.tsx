import { render, screen } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { GenerationPanel } from '../GenerationPanel'

// Mock the API
jest.mock('../generation.api', () => ({
  generationApi: {
    previewCode: jest.fn(),
    generateCode: jest.fn(),
    batchGenerate: jest.fn(),
    downloadCode: jest.fn(),
    batchDownload: jest.fn(),
  },
}))

// Mock sonner toast
jest.mock('sonner', () => ({
  toast: {
    success: jest.fn(),
    error: jest.fn(),
    info: jest.fn(),
    warning: jest.fn(),
  },
}))

const createTestQueryClient = () =>
  new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
      },
      mutations: {
        retry: false,
      },
    },
  })

const renderWithQueryClient = (component: React.ReactElement) => {
  const queryClient = createTestQueryClient()
  return render(
    <QueryClientProvider client={queryClient}>
      {component}
    </QueryClientProvider>
  )
}

describe('GenerationPanel', () => {
  it('renders generation panel with basic elements', () => {
    renderWithQueryClient(
      <GenerationPanel
        configId={1}
        tableName="test_table"
        moduleName="test"
        batchMode={false}
      />
    )

    // Check if main elements are present
    expect(screen.getByText('代码生成')).toBeInTheDocument()
    expect(screen.getByText('为表 test_table 生成代码')).toBeInTheDocument()
    expect(screen.getByText('生成选项')).toBeInTheDocument()
    expect(screen.getByText('代码预览')).toBeInTheDocument()
    expect(screen.getByText('生成结果')).toBeInTheDocument()
  })

  it('renders batch mode correctly', () => {
    renderWithQueryClient(
      <GenerationPanel
        configIds={[1, 2, 3]}
        batchMode={true}
      />
    )

    expect(screen.getByText('批量模式')).toBeInTheDocument()
    expect(screen.getByText('批量生成 3 个表的代码')).toBeInTheDocument()
  })

  it('shows generation options with default values', () => {
    renderWithQueryClient(
      <GenerationPanel
        configId={1}
        tableName="test_table"
        moduleName="test"
        batchMode={false}
      />
    )

    // Check if generation options are present
    expect(screen.getByText('实体类 (Entity)')).toBeInTheDocument()
    expect(screen.getByText('控制器 (Controller)')).toBeInTheDocument()
    expect(screen.getByText('服务层 (Service)')).toBeInTheDocument()
    expect(screen.getByText('数据访问层 (Mapper)')).toBeInTheDocument()
    expect(screen.getByText('数据传输对象 (DTO)')).toBeInTheDocument()
    expect(screen.getByText('前端代码 (React + TypeScript)')).toBeInTheDocument()
  })

  it('shows preset options', () => {
    renderWithQueryClient(
      <GenerationPanel
        configId={1}
        tableName="test_table"
        moduleName="test"
        batchMode={false}
      />
    )

    expect(screen.getByText('默认选项')).toBeInTheDocument()
    expect(screen.getByText('仅后端')).toBeInTheDocument()
    expect(screen.getByText('仅前端')).toBeInTheDocument()
    expect(screen.getByText('全部代码')).toBeInTheDocument()
  })

  it('shows action buttons', () => {
    renderWithQueryClient(
      <GenerationPanel
        configId={1}
        tableName="test_table"
        moduleName="test"
        batchMode={false}
      />
    )

    expect(screen.getByText('预览代码')).toBeInTheDocument()
    expect(screen.getByText('下载代码')).toBeInTheDocument()
    expect(screen.getByText('开始生成')).toBeInTheDocument()
  })
})