package com.ruanzh.base;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.Serializable;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * {@link BaseServiceImpl} 三步式业务方法与通用 CRUD/查询行为（Mapper 通过 Mockito 隔离）。
 */
@ExtendWith(MockitoExtension.class)
class BaseServiceImplTest {

    static class TestEntity {
        private Serializable id;
        private String name;

        TestEntity() {
        }

        TestEntity(Serializable id, String name) {
            this.id = id;
            this.name = name;
        }

        public Serializable getId() {
            return id;
        }

        public void setId(Serializable id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    interface TestMapper extends BaseMapper<TestEntity> {
    }

    static class TestServiceImpl extends BaseServiceImpl<TestMapper, TestEntity> {
    }

    @Mock
    private TestMapper mapper;

    private TestServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TestServiceImpl();
        ReflectionTestUtils.setField(service, "mapper", mapper);
    }

    @Test
    void save_and_saveBatch_delegateToMapper() {
        TestEntity entity = new TestEntity(1, "a");
        when(mapper.insert(entity)).thenReturn(1);
        assertTrue(service.save(entity));
        verify(mapper).insert(entity);

        assertTrue(service.saveBatch(List.of()));
        verify(mapper, never()).insertBatch(any());

        List<TestEntity> entities = Arrays.asList(new TestEntity(2, "b"), new TestEntity(3, "c"));
        when(mapper.insertBatch(entities)).thenReturn(2);
        assertTrue(service.saveBatch(entities));
    }

    @Test
    void saveOrUpdate_and_updateById_reportAffectedRows() {
        TestEntity entity = new TestEntity(1, "a");
        when(mapper.insertOrUpdate(entity, false)).thenReturn(1);
        assertTrue(service.saveOrUpdate(entity));

        when(mapper.update(entity)).thenReturn(0);
        assertFalse(service.updateById(entity));
        when(mapper.update(entity)).thenReturn(1);
        assertTrue(service.updateById(entity));
    }

    @Test
    void createEntity_runsCheckSaveSuccessAndClearCache() {
        TestEntity entity = new TestEntity(1, "a");
        when(mapper.insert(entity)).thenReturn(1);
        assertSame(entity, service.createEntity(entity));
        verify(mapper).insert(entity);

        TestEntity failed = new TestEntity(2, "b");
        when(mapper.insert(failed)).thenReturn(0);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.createEntity(failed));
        assertTrue(ex.getMessage().contains("创建实体失败"));
    }

    @Test
    void updateEntity_runsCheckUpdateSuccessAndClearCache() {
        TestEntity entity = new TestEntity(1, "a");
        when(mapper.update(entity)).thenReturn(1);
        assertSame(entity, service.updateEntity(entity));

        when(mapper.update(entity)).thenReturn(0);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.updateEntity(entity));
        assertTrue(ex.getMessage().contains("更新实体失败"));
    }

    @Test
    void deleteEntity_checksExistenceBeforeRemoval() {
        when(mapper.selectOneById(1)).thenReturn(new TestEntity(1, "a"));
        when(mapper.deleteById(1)).thenReturn(1);
        assertTrue(service.deleteEntity(1));

        when(mapper.selectOneById(2)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteEntity(2));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void batchDeleteEntity_validatesIdList() {
        RuntimeException empty = assertThrows(RuntimeException.class,
                () -> service.batchDeleteEntity(List.of()));
        assertTrue(empty.getMessage().contains("不能为空"));

        when(mapper.selectListByIds(Arrays.asList(1, 2)))
                .thenReturn(List.of(new TestEntity(1, "a")));
        RuntimeException partial = assertThrows(RuntimeException.class,
                () -> service.batchDeleteEntity(Arrays.asList(1, 2)));
        assertTrue(partial.getMessage().contains("部分实体不存在"));

        when(mapper.selectListByIds(Arrays.asList(1, 2)))
                .thenReturn(Arrays.asList(new TestEntity(1, "a"), new TestEntity(2, "b")));
        assertTrue(service.batchDeleteEntity(Arrays.asList(1, 2)));
    }

    @Test
    void getEntityById_existsByIdAndFirst() {
        when(mapper.selectOneById(1)).thenReturn(new TestEntity(1, "a"));
        assertEquals("a", service.getEntityById(1).getName());
        assertTrue(service.existsById(1));

        when(mapper.selectOneById(2)).thenReturn(null);
        assertFalse(service.existsById(2));
        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.getEntityById(2));
        assertTrue(ex.getMessage().contains("实体不存在"));

        QueryWrapper wrapper = QueryWrapper.create();
        when(mapper.selectOneByQuery(wrapper)).thenReturn(new TestEntity(3, "c"));
        assertEquals("c", service.getFirst(wrapper).getName());
    }

    @Test
    void queryHelpers_buildWrapperAndDelegateToMapper() {
        QueryDto dto = new QueryDto();
        dto.name = "alice";
        dto.status = 1;

        when(mapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(new TestEntity(1, "alice")));
        assertEquals(1, service.listWithQuery(dto).size());

        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(7L);
        assertEquals(7L, service.countWithQuery(dto));

        Page<TestEntity> page = new Page<>(1, 10);
        when(mapper.paginateAs(eq(page), any(QueryWrapper.class), isNull())).thenReturn(page);
        assertSame(page, service.pageWithQuery(page, dto));
    }

    @Test
    void importExportData_delegateToQueryHelpers() {
        QueryDto dto = new QueryDto();
        dto.name = "bob";
        when(mapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(new TestEntity(1, "bob")));
        assertEquals(1, service.exportData(dto).size());
        assertEquals(2, service.importData(Arrays.asList(
                new TestEntity(1, "a"), new TestEntity(2, "b"))));
    }

    @Test
    void deleteCheckAndBatchDelete_defaultImplementations() {
        when(mapper.selectOneById(1)).thenReturn(new TestEntity(1, "a"));
        assertEquals(1, service.deleteCheck(1).getId());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.batchDeleteCheck(null));
        assertTrue(ex.getMessage().contains("不能为空"));
    }

    @Test
    void pageWithQuery_pageSizeOverLimit_isClampedToMaxPageSize() {
        Page<TestEntity> page = new Page<>(2, 5000);
        when(mapper.paginateAs(eq(page), any(QueryWrapper.class), isNull())).thenReturn(page);

        service.pageWithQuery(page, new QueryDto());

        assertEquals(BaseServiceImpl.MAX_PAGE_SIZE, page.getPageSize(), "超限 pageSize 必须收敛到上限");
        assertEquals(2, page.getPageNumber());
        verify(mapper).paginateAs(eq(page), any(QueryWrapper.class), isNull());
    }

    @Test
    void pageWithQuery_pageSizeWithinLimit_isLeftUnchanged() {
        Page<TestEntity> page = new Page<>(1, 20);
        when(mapper.paginateAs(eq(page), any(QueryWrapper.class), isNull())).thenReturn(page);

        service.pageWithQuery(page, new QueryDto());

        assertEquals(20, page.getPageSize());
    }

    @Test
    void listWithQuery_appliesDefaultListLimit() {
        when(mapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(new TestEntity(1, "a")));

        service.listWithQuery(new QueryDto());

        org.mockito.ArgumentCaptor<QueryWrapper> captor =
                org.mockito.ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("limit"), "不分页 /list 必须带 LIMIT 上限: " + sql);
        assertTrue(sql.contains(String.valueOf(BaseServiceImpl.MAX_LIST_SIZE)), sql);
    }

    @Test
    void exportData_hasLargerButBoundedLimit() {
        when(mapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(new TestEntity(1, "a")));

        service.exportData(new QueryDto());

        org.mockito.ArgumentCaptor<QueryWrapper> captor =
                org.mockito.ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("limit"), "导出也必须有行数上限: " + sql);
        assertTrue(sql.contains(String.valueOf(BaseServiceImpl.MAX_EXPORT_SIZE)), sql);
    }

    static class QueryDto {
        private String name;
        private Integer status;
    }
}
