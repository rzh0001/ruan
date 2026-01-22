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
  type LucideIcon
} from 'lucide-react'

/**
 * 图标映射表
 * 将字符串图标名称映射到Lucide图标组件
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
  
  // 其他图标
  'Star': Star,
  'Heart': Heart,
  'Bell': Bell,
  'Mail': Mail,
  'Phone': Phone,
  'MapPin': MapPin,
  'Calendar': Calendar,
  'User': User,
  'UserPlus': UserPlus,
  'UserMinus': UserMinus,
  'UserCheck': UserCheck,
  'UserX': UserX,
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