import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * #(tableComment) 实体类型
 */
export interface #(className) extends BaseEntity {
#for(field : formFields)
  /** #(field.columnComment) */
  #(field.javaFieldName)#if(field.isNullable == 1)?#end: #(mapJavaTypeToTS(field.javaType))
#end
}

/**
 * #(tableComment) 创建DTO
 */
export interface #(className)CreateDto {
#for(field : formFields)
  /** #(field.columnComment) */
  #(field.javaFieldName)#if(field.isRequired != 1)?#end: #(mapJavaTypeToTS(field.javaType))
#end
}

/**
 * #(tableComment) 更新DTO
 */
export interface #(className)UpdateDto extends #(className)CreateDto {
  /** ID */
  id: number
  /** 版本号 */
  version?: number
}

/**
 * #(tableComment) 查询DTO
 */
export interface #(className)QueryDto extends BaseQuery {
#for(field : queryFields)
  /** #(field.columnComment) */
  #(field.javaFieldName)?: #(mapJavaTypeToTS(field.javaType))
#end
}

#if(isTreeStructure)
/**
 * #(tableComment) 树形结构VO
 */
export interface #(className)TreeVO extends #(className) {
  /** 子节点列表 */
  children?: #(className)TreeVO[]
}
#end