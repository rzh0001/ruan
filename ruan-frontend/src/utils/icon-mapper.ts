import { 
  Home, 
  Users, 
  Shield, 
  Building, 
  Menu as MenuIcon,
  Clock,
  TrendingUp,
  Code,
  Settings,
  Database,
  Cog,
  FileText,
  Folder,
  FolderOpen,
  FolderKanban,
  ListTodo,
  BookMarked,
  Plus,
  Edit,
  Trash2,
  Search,
  Download,
  Upload,
  Eye,
  EyeOff,
  Lock,
  Unlock,
  Star,
  Heart,
  Bell,
  Mail,
  Phone,
  MapPin,
  Calendar,
  User,
  UserPlus,
  UserMinus,
  UserCheck,
  UserX,
  // 新增常用图标
  Activity,
  AlertCircle,
  Archive,
  ArrowLeft,
  ArrowRight,
  ArrowUp,
  ArrowDown,
  BarChart,
  Bookmark,
  Camera,
  Check,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  ChevronUp,
  Circle,
  Copy,
  CreditCard,
  DollarSign,
  ExternalLink,
  File,
  Filter,
  Flag,
  Gift,
  Grid,
  HardDrive,
  Image,
  Info,
  Key,
  Layers,
  Layout,
  Link,
  List,
  MessageCircle,
  MessageSquare,
  Minus,
  Monitor,
  MoreHorizontal,
  MoreVertical,
  Music,
  Navigation,
  Package,
  PieChart,
  Play,
  RefreshCw,
  Save,
  Send,
  Server,
  Share,
  ShoppingCart,
  Sliders,
  Square,
  Table,
  Tag,
  Target,
  ThumbsUp,
  Truck,
  Video,
  Wifi,
  X,
  Zap,
  // 表情图标
  Smile,
  Laugh,
  Frown,
  Meh,
  type LucideIcon
} from 'lucide-react'

/**
 * 扩展的图标映射表
 * 包含更多常用图标
 */
export const iconMap: Record<string, LucideIcon> = {
  // 基础图标
  'Home': Home,
  'Users': Users,
  'Shield': Shield,
  'Building': Building,
  'Menu': MenuIcon,
  'Clock': Clock,
  'TrendingUp': TrendingUp,
  'Code': Code,
  'Settings': Settings,
  'Database': Database,
  'Cog': Cog,
  'FileText': FileText,
  'Folder': Folder,
  'FolderOpen': FolderOpen,
  'FolderKanban': FolderKanban,
  'ListTodo': ListTodo,
  'BookMarked': BookMarked,
  
  // 操作图标
  'Plus': Plus,
  'Edit': Edit,
  'Trash2': Trash2,
  'Search': Search,
  'Download': Download,
  'Upload': Upload,
  'Eye': Eye,
  'EyeOff': EyeOff,
  'Lock': Lock,
  'Unlock': Unlock,
  'Copy': Copy,
  'Save': Save,
  'Send': Send,
  'Share': Share,
  'RefreshCw': RefreshCw,
  
  // 导航图标
  'ArrowLeft': ArrowLeft,
  'ArrowRight': ArrowRight,
  'ArrowUp': ArrowUp,
  'ArrowDown': ArrowDown,
  'ChevronDown': ChevronDown,
  'ChevronLeft': ChevronLeft,
  'ChevronRight': ChevronRight,
  'ChevronUp': ChevronUp,
  'Navigation': Navigation,
  'ExternalLink': ExternalLink,
  'Link': Link,
  
  // 界面图标
  'Layout': Layout,
  'Grid': Grid,
  'List': List,
  'Table': Table,
  'Layers': Layers,
  'Monitor': Monitor,
  'MoreHorizontal': MoreHorizontal,
  'MoreVertical': MoreVertical,
  'Filter': Filter,
  'Sliders': Sliders,
  
  // 状态图标
  'Check': Check,
  'X': X,
  'Minus': Minus,
  'Circle': Circle,
  'Square': Square,
  'AlertCircle': AlertCircle,
  'Info': Info,
  'Activity': Activity,
  
  // 文件图标
  'File': File,
  'Archive': Archive,
  'Image': Image,
  'Video': Video,
  'Music': Music,
  'Camera': Camera,
  
  // 商务图标
  'Calendar': Calendar,
  'DollarSign': DollarSign,
  'CreditCard': CreditCard,
  'ShoppingCart': ShoppingCart,
  'Package': Package,
  'Truck': Truck,
  'BarChart': BarChart,
  'PieChart': PieChart,
  'Target': Target,
  
  // 社交图标
  'Star': Star,
  'Heart': Heart,
  'ThumbsUp': ThumbsUp,
  'Bookmark': Bookmark,
  'Flag': Flag,
  'Gift': Gift,
  'Tag': Tag,
  
  // 通讯图标
  'Bell': Bell,
  'Mail': Mail,
  'Phone': Phone,
  'MessageCircle': MessageCircle,
  'MessageSquare': MessageSquare,
  
  // 用户图标
  'User': User,
  'UserPlus': UserPlus,
  'UserMinus': UserMinus,
  'UserCheck': UserCheck,
  'UserX': UserX,
  
  // 系统图标
  'Server': Server,
  'HardDrive': HardDrive,
  'Wifi': Wifi,
  'Key': Key,
  'Zap': Zap,
  
  // 媒体图标
  'Play': Play,
  
  // 位置图标
  'MapPin': MapPin,
  
  // 表情图标
  'Smile': Smile,
  'Laugh': Laugh,
  'Frown': Frown,
  'Meh': Meh,
}

/**
 * 根据图标名称获取图标组件
 * @param iconName 图标名称
 * @returns 图标组件，如果找不到则返回默认图标
 */
export function getIcon(iconName?: string): LucideIcon {
  if (!iconName) {
    return FileText // 默认图标
  }
  
  return iconMap[iconName] || FileText
}

/**
 * 获取所有可用的图标名称
 * @returns 图标名称数组
 */
export function getAvailableIconNames(): string[] {
  return Object.keys(iconMap)
}

/**
 * 检查图标名称是否有效
 * @param iconName 图标名称
 * @returns 是否有效
 */
export function isValidIconName(iconName: string): boolean {
  return iconName in iconMap
}
