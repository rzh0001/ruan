import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { #(entityName)Api } from './#(entityName).api'
import type { #(entityClassName), #(entityClassName)QueryDto, #(entityClassName)CreateDto, #(entityClassName)UpdateDto } from './#(entityName).types'

/**
 * #(tableComment)数据查询Hook
 */
export function use#(entityClassName)s(params: #(entityClassName)QueryDto) {
  return useQuery({
    queryKey: ['#(entityName)s', params],
    queryFn: () => #(entityName)Api.getList(params),
  })
}

/**
 * #(tableComment)详情查询Hook
 */
export function use#(entityClassName)(id: number) {
  return useQuery({
    queryKey: ['#(entityName)', id],
    queryFn: () => #(entityName)Api.getById(id),
    enabled: !!id,
  })
}