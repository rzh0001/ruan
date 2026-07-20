package com.ruanzh.web.domain;

import com.mybatisflex.core.paginate.Page;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 统一分页返回结果
 * <p>
 * 将 MyBatis-Flex 的 Page 对象转换为前端友好的固定格式，
 * 前端只需解析 list / total / pageNum / pageSize 四个固定字段。
 * </p>
 *
 * @param <T> 数据类型
 * @author ruanzh
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "统一分页返回结果")
public class PageResult<T> {

    @Schema(description = "数据列表")
    private List<T> list;

    @Schema(description = "总记录数", example = "100")
    private long total;

    @Schema(description = "当前页码", example = "1")
    private int pageNum;

    @Schema(description = "每页大小", example = "10")
    private int pageSize;

    /**
     * 从 MyBatis-Flex Page 对象构建 PageResult
     *
     * @param page MyBatis-Flex 分页对象
     * @param <T>  数据类型
     * @return 统一分页结果
     */
    public static <T> PageResult<T> of(Page<T> page) {
        return PageResult.<T>builder()
                .list(page.getRecords())
                .total(page.getTotalRow())
                .pageNum((int) page.getPageNumber())
                .pageSize((int) page.getPageSize())
                .build();
    }
}
