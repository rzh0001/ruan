package com.ruanzh.util;

import com.mybatisflex.core.paginate.Page;

/**
 * 分页参数安全构造。
 *
 * <p>record 查询 DTO 的 {@code pageNum}/{@code pageSize} 在请求未传时为 {@code null}，
 * 直接 {@code new Page<>(dto.pageNum(), dto.pageSize())} 会在 {@code Number.longValue()}
 * 处抛 NPE（500）。{@link #of(Integer, Integer)} 将 null 或非正数兜底为默认值并收敛页大小上限，
 * 控制器/服务统一用它构造分页对象。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class PageUtils {

    /** 默认页码。 */
    public static final int DEFAULT_PAGE_NUM = 1;

    /** 默认页大小。 */
    public static final int DEFAULT_PAGE_SIZE = 10;

    /** 单页最大条数（与 BaseServiceImpl.MAX_PAGE_SIZE 保持一致）。 */
    public static final int MAX_PAGE_SIZE = 100;

    private PageUtils() {
    }

    /**
     * 安全构造分页对象：null/非正数页码 → 1，null/非正数页大小 → 10，页大小上限 100。
     *
     * @param pageNum  页码（可为 null）
     * @param pageSize 页大小（可为 null）
     * @return 分页对象（永不为 null）
     */
    public static <T> Page<T> of(Integer pageNum, Integer pageSize) {
        int num = (pageNum == null || pageNum < 1) ? DEFAULT_PAGE_NUM : pageNum;
        int size = (pageSize == null || pageSize < 1) ? DEFAULT_PAGE_SIZE : pageSize;
        if (size > MAX_PAGE_SIZE) {
            size = MAX_PAGE_SIZE;
        }
        return new Page<>(num, size);
    }
}
