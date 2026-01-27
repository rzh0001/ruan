import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * #(tableComment) 实体类型
 */
export interface #(className) extends BaseEntity {
#for(field : formFields)
  /** #if(field.fieldDescription)#(field.fieldDescription)#else#(field.columnComment)#end */
  #(field.javaFieldName)#if(field.isNullable == 1)?#end: #(mapJavaTypeToTS(field.javaType))
#end
}

/**
 * #(tableComment) 创建DTO
 */
export interface #(className)CreateDto {
#for(field : formFields)
  /** #if(field.fieldDescription)#(field.fieldDescription)#else#(field.columnComment)#end */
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
  /** #if(field.fieldDescription)#(field.fieldDescription)#else#(field.columnComment)#end */
  #(field.javaFieldName)?: #(mapJavaTypeToTS(field.javaType))
#end
}