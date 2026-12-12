package com.ruanzh.sys.service.biz;
import java.util.UUID;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.vo.SysDictDataSimpleVO;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import com.ruanzh.sys.service.SysDictDataService;
import com.ruanzh.util.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.ruanzh.sys.entity.table.SysDictDataTableDef.SYS_DICT_DATA;

/**
 * 字典数据业务服务层
 * 处理复杂的字典数据业务逻辑
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysDictDataBizService {

    private final SysDictDataService sysDictDataService;
    private final RedisUtil redisUtil;
    private final CacheManager cacheManager;

    /**
     * 根据字典类型获取树形结构数据
     *
     * @param dictCode 字典标识
     * @return 树形结构列表
     */
    public List<SysDictDataTreeVO> getTreeByDictCode(String dictCode) {
        log.debug("获取字典树形数据: dictCode={}", dictCode);
        
        // 查询指定字典类型的所有数据，按排序字段排序
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DICT_DATA.DICT_CODE.eq(dictCode))
                .orderBy(SYS_DICT_DATA.SORT_ORDER.asc(), SYS_DICT_DATA.ID.asc());
        
        List<SysDictData> allRecords = sysDictDataService.getMapper().selectListByQuery(queryWrapper);
        
        if (allRecords.isEmpty()) {
            log.debug("未找到字典数据: dictCode={}", dictCode);
            return List.of();
        }
        
        // 转换为TreeVO
        List<SysDictDataTreeVO> treeVOs = allRecords.stream()
                .map(this::convertToTreeVO)
                .collect(Collectors.toList());
        
        // 构建树形结构
        List<SysDictDataTreeVO> result = buildTree(treeVOs, null);
        log.debug("获取字典树形数据完成: dictCode={}, 结果数量={}", dictCode, result.size());
        
        return result;
    }

    /**
     * 根据字典类型获取字典数据列表
     *
     * @param dictCode 字典标识
     * @return 字典数据列表
     */
    public List<SysDictData> getListByDictCode(String dictCode) {
        log.debug("获取字典数据列表: dictCode={}", dictCode);
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DICT_DATA.DICT_CODE.eq(dictCode))
                .orderBy(SYS_DICT_DATA.SORT_ORDER.asc(), SYS_DICT_DATA.ID.asc());
        
        List<SysDictData> result = sysDictDataService.getMapper().selectListByQuery(queryWrapper);
        log.debug("获取字典数据列表完成: dictCode={}, 结果数量={}", dictCode, result.size());
        
        return result;
    }

    /**
     * 获取所有字典数据（按字典编码归类）
     *
     * @return 按字典编码归类的字典数据
     */
    public Map<String, List<SysDictData>> getAllGroupedByDictCode() {
        log.debug("获取所有字典数据（按字典编码归类）");
        
        // 查询所有启用状态的字典数据
        QueryWrapper queryWrapper = QueryWrapper.create()
                .orderBy(SYS_DICT_DATA.DICT_CODE.asc(), SYS_DICT_DATA.SORT_ORDER.asc(), SYS_DICT_DATA.ID.asc());
        
        List<SysDictData> allRecords = sysDictDataService.getMapper().selectListByQuery(queryWrapper);
        
        // 按字典编码分组
        Map<String, List<SysDictData>> result = allRecords.stream()
                .collect(Collectors.groupingBy(SysDictData::getDictCode));
        
        log.debug("获取所有字典数据完成: 字典类型数量={}, 总数据量={}", result.size(), allRecords.size());
        
        return result;
    }

    /**
     * 获取所有字典数据（按字典编码归类，精简版）
     *
     * @return 按字典编码归类的字典数据（精简版）
     */
    public Map<String, List<SysDictDataSimpleVO>> getAllGroupedSimple() {
        log.debug("获取所有字典数据（按字典编码归类，精简版）");
        
        // 查询所有启用状态的字典数据
        QueryWrapper queryWrapper = QueryWrapper.create()
                .orderBy(SYS_DICT_DATA.DICT_CODE.asc(), SYS_DICT_DATA.SORT_ORDER.asc(), SYS_DICT_DATA.ID.asc());
        
        List<SysDictData> allRecords = sysDictDataService.getMapper().selectListByQuery(queryWrapper);
        
        // 转换为精简VO并按字典编码分组
        Map<String, List<SysDictDataSimpleVO>> result = allRecords.stream()
                .map(SysDictDataSimpleVO::of)
                .collect(Collectors.groupingBy(SysDictDataSimpleVO::dictCode));
        
        log.debug("获取所有字典数据（精简版）完成: 字典类型数量={}, 总数据量={}", result.size(), allRecords.size());
        
        return result;
    }

    /**
     * 根据字典编码和字典值获取字典标签
     *
     * @param dictCode 字典编码
     * @param dictValue 字典值
     * @return 字典标签，未找到时返回字典值本身
     */
    public String getDictLabel(String dictCode, String dictValue) {
        if (dictCode == null || dictValue == null) {
            return dictValue;
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DICT_DATA.DICT_CODE.eq(dictCode))
                .and(SYS_DICT_DATA.DICT_VALUE.eq(dictValue));

        SysDictData dictData = sysDictDataService.getMapper().selectOneByQuery(queryWrapper);
        
        return dictData != null ? dictData.getDictLabel() : dictValue;
    }

    /**
     * 根据字典编码和字典标签获取字典值
     *
     * @param dictCode 字典编码
     * @param dictLabel 字典标签
     * @return 字典值，未找到时返回字典标签本身
     */
    public String getDictValue(String dictCode, String dictLabel) {
        if (dictCode == null || dictLabel == null) {
            return dictLabel;
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DICT_DATA.DICT_CODE.eq(dictCode))
                .and(SYS_DICT_DATA.DICT_LABEL.eq(dictLabel));

        SysDictData dictData = sysDictDataService.getMapper().selectOneByQuery(queryWrapper);
        
        return dictData != null ? dictData.getDictValue() : dictLabel;
    }

    /**
     * 检查字典值是否存在
     *
     * @param dictCode 字典编码
     * @param dictValue 字典值
     * @return 是否存在
     */
    public boolean existsDictValue(String dictCode, String dictValue) {
        if (dictCode == null || dictValue == null) {
            return false;
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DICT_DATA.DICT_CODE.eq(dictCode))
                .and(SYS_DICT_DATA.DICT_VALUE.eq(dictValue));

        return sysDictDataService.getMapper().selectCountByQuery(queryWrapper) > 0;
    }

    /**
     * 刷新字典缓存。
     *
     * <p>字典数据读取可能经由 Spring Cache（Redis 缓存管理器）或直接使用 Redis 键缓存。
     * 当字典数据变更时，清除对应字典编码的缓存条目；{@code dictCode} 为空时清空整张字典缓存表，
     * 确保前端后续读取到数据库中的新值。</p>
     *
     * @param dictCode 字典编码，为null或空白时刷新所有字典缓存
     */
    public void refreshCache(String dictCode) {
        log.info("刷新字典缓存: dictCode={}", dictCode);
        String[] cacheNames = {"sys:dict:list", "sys:dict:tree", "sys:dict:all", "sys:dict:data"};
        if (dictCode == null || dictCode.isBlank()) {
            for (String cacheName : cacheNames) {
                Cache cache = cacheManager.getCache(cacheName);
                if (cache != null) {
                    cache.clear();
                }
            }
            log.info("已清空全部字典缓存");
            return;
        }
        String code = dictCode.trim();
        for (String cacheName : cacheNames) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.evict(code);
            }
        }
        // 兼容直接使用字面量 Redis 键的缓存
        redisUtil.delete("sys:dict:list:" + code);
        redisUtil.delete("sys:dict:tree:" + code);
        redisUtil.delete("sys:dict:data:" + code);
        redisUtil.delete("dict:" + code);
        log.info("已清除字典缓存: dictCode={}", code);
    }

    /**
     * 将实体转换为TreeVO
     */
    private SysDictDataTreeVO convertToTreeVO(SysDictData entity) {
        SysDictDataTreeVO treeVO = new SysDictDataTreeVO();
        treeVO.setId(entity.getId());
        treeVO.setDictCode(entity.getDictCode());
        treeVO.setDictLabel(entity.getDictLabel());
        treeVO.setDictValue(entity.getDictValue());
        treeVO.setParentId(entity.getParentId());
        treeVO.setSortOrder(entity.getSortOrder());
        treeVO.setTagColor(entity.getTagColor());
        treeVO.setRemark(entity.getRemark());
        return treeVO;
    }

    /**
     * 构建树形结构
     */
    private List<SysDictDataTreeVO> buildTree(List<SysDictDataTreeVO> allRecords, UUID parentId) {
        if (allRecords == null || allRecords.isEmpty()) {
            return List.of();
        }

        // 按父ID分组
        Map<UUID, List<SysDictDataTreeVO>> recordMap = allRecords.stream()
                .collect(Collectors.groupingBy(record -> {
                    return record.getParentId();
                }));
        
        // 为每个节点设置子节点
        for (SysDictDataTreeVO record : allRecords) {
            List<SysDictDataTreeVO> children = recordMap.get(record.getId());
            if (children != null && !children.isEmpty()) {
                record.setChildren(children);
            }
        }
        
        // 如果指定了parentId，返回该父节点的子节点
        if (parentId != null) {
            return recordMap.getOrDefault(parentId, List.of());
        }
        
        // 否则返回顶级节点（parentId为0或null的节点）
        return recordMap.getOrDefault(0L, List.of());
    }
}