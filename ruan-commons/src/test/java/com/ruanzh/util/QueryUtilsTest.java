package com.ruanzh.util;

import com.mybatisflex.core.query.QueryWrapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link QueryUtils} 动态查询条件构建：分页字段跳过、空值跳过、LIKE/EQ/IN、继承字段与 Record。
 */
class QueryUtilsTest {

    static class QueryDto {
        private Integer pageNum;
        private Integer pageSize;
        private String name;
        private String loginName;
        private String remark;
        private Integer status;
        private List<Long> id;
        private BigDecimal amount;
        private LocalDateTime createdAt;

        QueryDto() {
        }

        QueryDto page(Integer pageNum, Integer pageSize) {
            this.pageNum = pageNum;
            this.pageSize = pageSize;
            return this;
        }

        QueryDto name(String name) {
            this.name = name;
            return this;
        }

        QueryDto loginName(String loginName) {
            this.loginName = loginName;
            return this;
        }

        QueryDto remark(String remark) {
            this.remark = remark;
            return this;
        }

        QueryDto status(Integer status) {
            this.status = status;
            return this;
        }

        QueryDto id(Long... ids) {
            this.id = Arrays.asList(ids);
            return this;
        }

        QueryDto amount(BigDecimal amount) {
            this.amount = amount;
            return this;
        }

        QueryDto createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }
    }

    static class ChildDto extends QueryDto {
        private String title;

        ChildDto title(String title) {
            this.title = title;
            return this;
        }
    }

    record RecordQuery(String name, Integer status) {
    }

    private static String sql(QueryWrapper wrapper) {
        return wrapper.toSQL().toLowerCase();
    }

    @Test
    void nullDto_producesEmptyWrapper() {
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(null, QueryDto.class);
        assertNotNull(wrapper);
        assertFalse(sql(wrapper).contains("where"));
    }

    @Test
    void paginationOnlyDto_isSkipped() {
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(new QueryDto().page(1, 10), QueryDto.class);
        assertFalse(sql(wrapper).contains("where"));
    }

    @Test
    void blankStringFields_areSkipped() {
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(new QueryDto().name("   "), QueryDto.class);
        assertFalse(sql(wrapper).contains("where"));
    }

    @Test
    void nameField_usesLikeCondition() {
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(new QueryDto().name("alice"), QueryDto.class);
        String sql = sql(wrapper);
        assertTrue(sql.contains("like"), sql);
        assertTrue(sql.contains("%alice%"), sql);
    }

    @Test
    void loginNameField_usesLikeCondition() {
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(new QueryDto().loginName("admin"), QueryDto.class);
        String sql = sql(wrapper);
        assertTrue(sql.contains("login_name"), sql);
        assertTrue(sql.contains("like"), sql);
    }

    @Test
    void numericField_usesEquality() {
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(new QueryDto().status(1), QueryDto.class);
        String sql = sql(wrapper);
        assertTrue(sql.contains("status = 1"), sql);
        assertFalse(sql.contains("like"), sql);
    }

    @Test
    void listField_usesInCondition() {
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(new QueryDto().id(1L, 2L, 3L), QueryDto.class);
        String sql = sql(wrapper);
        assertTrue(sql.contains("in"), sql);
        assertTrue(sql.contains("1, 2, 3") || sql.contains("1,2,3"), sql);
    }

    @Test
    void emptyListField_isSkipped() {
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(new QueryDto().id(), QueryDto.class);
        assertFalse(sql(wrapper).contains("in"), sql(wrapper));
    }

    @Test
    void mixedFields_combineAllConditions() {
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(
                new QueryDto().name("bob").status(2).amount(new BigDecimal("9.99")), QueryDto.class);
        String sql = sql(wrapper);
        assertTrue(sql.contains("%bob%"), sql);
        assertTrue(sql.contains("status = 2"), sql);
        assertTrue(sql.contains("amount"), sql);
    }

    @Test
    void inheritedFields_areIncluded() {
        ChildDto child = new ChildDto();
        child.name("carol");
        child.title("经理");
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(child, QueryDto.class);
        String sql = sql(wrapper);
        assertTrue(sql.contains("%carol%"), sql);
        assertTrue(sql.contains("title"), sql);
    }

    @Test
    void recordDto_usesAccessorMethods() {
        QueryWrapper wrapper = QueryUtils.buildQueryWrapper(new RecordQuery("dave", 3), QueryDto.class);
        String sql = sql(wrapper);
        assertTrue(sql.contains("%dave%"), sql);
        assertTrue(sql.contains("status = 3"), sql);
    }

    @Test
    void addDefaultOrder_appendsUpdatedDesc() {
        QueryWrapper wrapper = QueryWrapper.create();
        QueryUtils.addDefaultOrder(wrapper, QueryDto.class);
        assertTrue(sql(wrapper).contains("updated desc"), sql(wrapper));
    }
}
