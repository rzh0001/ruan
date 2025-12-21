package com.ruanzh.web.query;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 查询DTO基类
 * 包含通用的分页和排序字段
 */
@Data
public abstract class BaseQueryDto {
    
    /** 页码 */
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum = 1;
    
    /** 页大小 */
    @Min(value = 1, message = "页大小不能小于1")
    @Max(value = 100, message = "页大小不能超过100")
    private Integer pageSize = 10;
    
    /** 排序字段 */
    private String orderBy;
    
    /** 排序方向: asc/desc */
    private String orderDirection = "desc";
    
    /**
     * 获取有效的页码
     */
    public Integer getEffectivePageNum() {
        return pageNum != null && pageNum > 0 ? pageNum : 1;
    }
    
    /**
     * 获取有效的页大小
     */
    public Integer getEffectivePageSize() {
        return pageSize != null && pageSize > 0 ? Math.min(pageSize, 100) : 10;
    }
    
    /**
     * 是否升序排序
     */
    public boolean isAsc() {
        return "asc".equalsIgnoreCase(orderDirection);
    }
}