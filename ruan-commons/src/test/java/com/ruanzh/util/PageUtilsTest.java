package com.ruanzh.util;

import com.mybatisflex.core.paginate.Page;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link PageUtils#of(Integer, Integer)}：record DTO 分页参数为 null/非正数时不 NPE，并收敛上限。
 */
class PageUtilsTest {

    @Test
    void nullPageNumAndPageSize_fallBackToDefaultsWithoutNpe() {
        Page<Object> page = PageUtils.of(null, null);
        assertEquals(PageUtils.DEFAULT_PAGE_NUM, page.getPageNumber());
        assertEquals(PageUtils.DEFAULT_PAGE_SIZE, page.getPageSize());
    }

    @Test
    void nonPositiveValues_fallBackToDefaults() {
        Page<Object> page = PageUtils.of(0, -5);
        assertEquals(1, page.getPageNumber());
        assertEquals(10, page.getPageSize());
    }

    @Test
    void validValuesArePreservedAndSizeIsCappedAtMax() {
        Page<Object> normal = PageUtils.of(3, 20);
        assertEquals(3, normal.getPageNumber());
        assertEquals(20, normal.getPageSize());

        Page<Object> huge = PageUtils.of(1, 100000);
        assertEquals(PageUtils.MAX_PAGE_SIZE, huge.getPageSize(), "超大 pageSize 收敛到上限 100");
        assertEquals(1, huge.getPageNumber());
    }
}
