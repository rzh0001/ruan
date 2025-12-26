import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * #(tableComment)实体类型 - 与后端#(entityClassName)完全对应
 */
export interface #(entityClassName) extends BaseEntity {
#for(column : table.columns)
  /** #(processColumnComment(column.comment)) */
  #(column.property)#if(column.nullable == 1)?#end: #if(column.propertySimpleType == "String")string#elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")number#elseif(column.propertySimpleType == "LocalDateTime")string#else#(column.propertySimpleType.toLowerCase())#end

#end
}

/**
 * #(tableComment)创建DTO
 */
export interface #(frontendComponentName)CreateDto {
#for(column : table.columns)
  #if(column.property != "id" && column.property != "created" && column.property != "updated" && column.property != "createdBy" && column.property != "updatedBy" && column.property != "version")
  /** #(processColumnComment(column.comment)) */
  #(column.property)#if(column.nullable == 1)?#end: #if(column.propertySimpleType == "String")string#elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")number#elseif(column.propertySimpleType == "LocalDateTime")string#else#(column.propertySimpleType.toLowerCase())#end

  #end
#end
}

/**
 * #(tableComment)更新DTO
 */
export interface #(frontendComponentName)UpdateDto extends #(frontendComponentName)CreateDto {
  /** ID */
  id: number
  
  /** 版本号 */
  version?: number
}

/**
 * #(tableComment)查询DTO
 */
export interface #(frontendComponentName)QueryDto extends BaseQuery {
#for(column : table.columns)
  #set(isCommonField = column.property == "id" || column.property == "created" || column.property == "createdBy" || column.property == "updated" || column.property == "updatedBy" || column.property == "version")
  #if(!isCommonField)
  /** #(processColumnComment(column.comment)) */
  #(column.property)?: #if(column.propertySimpleType == "String")string#elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")number#elseif(column.propertySimpleType == "LocalDateTime")string#else#(column.propertySimpleType.toLowerCase())#end

  #end
#end
}

/**
 * #(tableComment)视图对象
 */
export interface #(frontendComponentName)VO extends #(entityClassName) {
  // 可以在这里添加额外的显示字段
}

#if(isTreeMode)
/**
 * #(tableComment)树形视图对象
 */
export interface #(entityClassName)TreeVO {
  /** ID */
  id: number
  /** 名称 */
  name: string
  /** 父级ID */
  parentId?: number
  /** 状态 */
  status?: number
#for(column : table.columns)
#if(column.name != 'id' && column.name != 'parent_id' && column.name != 'status' && column.name != 'created' && column.name != 'updated' && column.name != 'created_by' && column.name != 'updated_by' && column.name != 'version')
  /** #(processColumnComment(column.comment)) */
  #(column.property)?: #if(column.propertySimpleType == "String")string#elseif(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")number#elseif(column.propertySimpleType == "LocalDateTime")string#else#(column.propertySimpleType.toLowerCase())#end
#end
#end
  /** 子#(tableComment)列表 */
  children?: #(entityClassName)TreeVO[]
}
#end