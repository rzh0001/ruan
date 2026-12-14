package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.dao.SysDictDataMapper;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import com.ruanzh.sys.service.SysDictDataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * {@link SysDictDataBizService#getTreeByDictCode(String)} 的树构造回归测试。
 *
 * <p>重点覆盖 UUID 改造后根节点 parentId 为 null 的场景：
 * 旧实现用 Long 哨兵 {@code 0L} 取顶级节点且未处理 groupingBy 的 null key，
 * 会抛 NPE 或永远返回空列表。</p>
 */
@ExtendWith(MockitoExtension.class)
class SysDictDataBizServiceTest {

    @Mock
    private SysDictDataService sysDictDataService;

    @Mock
    private SysDictDataMapper sysDictDataMapper;

    @InjectMocks
    private SysDictDataBizService service;

    @BeforeEach
    void setUp() {
        when(sysDictDataService.getMapper()).thenReturn(sysDictDataMapper);
    }

    private SysDictData dictData(UUID id, UUID parentId, String label, String value) {
        SysDictData entity = new SysDictData();
        entity.setId(id);
        entity.setParentId(parentId);
        entity.setDictCode("test_dict");
        entity.setDictLabel(label);
        entity.setDictValue(value);
        entity.setSortOrder(1);
        return entity;
    }

    @Test
    void getTreeByDictCode_rootNodesAreReturnedWithChildren() {
        UUID rootId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        SysDictData root = dictData(rootId, null, "根节点", "root");
        SysDictData child = dictData(childId, rootId, "子节点", "child");

        // 乱序返回，验证树构造不依赖入参顺序
        when(sysDictDataMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(Arrays.asList(child, root));
        when(sysDictDataService.getById(rootId)).thenReturn(root);

        List<SysDictDataTreeVO> tree = service.getTreeByDictCode("test_dict");

        assertEquals(1, tree.size());
        SysDictDataTreeVO rootVo = tree.get(0);
        assertEquals(rootId, rootVo.getId());
        assertEquals("根节点", rootVo.getParentLabel());
        assertNotNull(rootVo.getChildren());
        assertEquals(1, rootVo.getChildren().size());
        SysDictDataTreeVO childVo = rootVo.getChildren().get(0);
        assertEquals(childId, childVo.getId());
        assertEquals(rootId, childVo.getParentId());
        assertEquals("根节点", childVo.getParentLabel());
    }

    @Test
    void getTreeByDictCode_orphanNodesAreNotReturnedAsRoot() {
        UUID orphanParentId = UUID.randomUUID();
        SysDictData orphan = dictData(UUID.randomUUID(), orphanParentId, "孤立节点", "orphan");

        when(sysDictDataMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(orphan));
        when(sysDictDataService.getById(orphanParentId)).thenReturn(null);

        assertTrue(service.getTreeByDictCode("test_dict").isEmpty());
    }

    @Test
    void getTreeByDictCode_emptyResultReturnsEmptyList() {
        when(sysDictDataMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of());

        assertTrue(service.getTreeByDictCode("test_dict").isEmpty());
    }
}
