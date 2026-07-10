package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.service.SysMenuService;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import java.util.List;
import static com.ruanzh.sys.entity.table.SysMenuTableDef.SYS_MENU;

/**
 * 菜单表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl  implements SysMenuService{

    private final SysMenuMapper sysMenuMapper;

    @Override
    public BaseMapper<SysMenu> getMapper() {
        return sysMenuMapper;
    }

    @Override
    public Class<SysMenu> getEntityClass() {
        return SysMenu.class;
    }

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public SysMenu createCheck(SysMenu entity) {
        // TODO: 实现创建前的业务检查逻辑
        // 例如：数据验证、重复性检查、默认值设置等
        log.debug("执行创建前检查: {}", entity);
        
        return entity;
    }

    /**
     * 更新前检查
     * 子类可以重写此方法实现更新前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public SysMenu updateCheck(SysMenu entity) {
        // TODO: 实现更新前的业务检查逻辑
        // 例如：数据验证、权限检查、版本控制等
        log.debug("执行更新前检查: {}", entity);
        
        return entity;
    }

    /**
     * 删除前检查
     * 子类可以重写此方法实现删除前的业务检查
     * 
     * @param id 实体ID
     * @return 要删除的实体（用于删除后处理）
     * @throws RuntimeException 当实体不存在或不允许删除时抛出异常
     */
    @Override
    public SysMenu deleteCheck(java.io.Serializable id) {
        // TODO: 实现删除前的业务检查逻辑
        // 例如：关联数据检查、权限验证、业务规则验证等
        log.debug("执行删除前检查: id={}", id);
        
        // 检查实体是否存在
        SysMenu entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "菜单表不存在，无法删除，ID: " + id);
        }
        
        // TODO: 添加具体的业务检查逻辑
        
        return entity;
    }

    /**
     * 获取树形结构数据
     *
     * @return 树形结构列表
     */
    @Override
    public List<SysMenuTreeVO> getTree() {
        // 查询所有数据，按排序字段排序
        QueryWrapper queryWrapper = QueryWrapper.create()
                .orderBy(SYS_MENU.SORT_ORDER.asc(), SYS_MENU.ID.asc());
        
        List<SysMenu> allRecords = sysMenuMapper.selectListByQuery(queryWrapper);
        
        // 转换为TreeVO
        List<SysMenuTreeVO> treeVOs = allRecords.stream()
                .map(this::convertToTreeVO)
                .collect(java.util.stream.Collectors.toList());
        
        // 构建树形结构
        return buildTree(treeVOs, null);
    }

    /**
     * 获取导航菜单树形结构（前端导航用）
     * 只返回非隐藏的菜单项，用于前端导航显示
     *
     * @return 导航菜单树形结构列表
     */
    @Override
    public List<SysMenuTreeVO> getNavigationTree() {
        log.info("开始获取导航菜单树形结构");
        
        // 查询非隐藏的菜单，按排序字段排序
        // 注意：is_hidden字段可能为NULL，需要特殊处理
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_MENU.IS_HIDDEN.eq(0).or(SYS_MENU.IS_HIDDEN.isNull())) // 查询非隐藏的菜单（包括NULL值）
                .orderBy(SYS_MENU.SORT_ORDER.asc(), SYS_MENU.ID.asc());
        
        List<SysMenu> allRecords = sysMenuMapper.selectListByQuery(queryWrapper);
        log.info("查询到 {} 条可见的菜单记录", allRecords.size());
        
        // 打印查询到的菜单信息（调试用）
        for (SysMenu menu : allRecords) {
            log.debug("菜单: id={}, name={}, code={}, parentId={}, path={}, isHidden={}", 
                menu.getId(), menu.getMenuName(), menu.getMenuCode(), 
                menu.getParentId(), menu.getPath(), menu.getIsHidden());
        }
        
        // 转换为TreeVO
        List<SysMenuTreeVO> treeVOs = allRecords.stream()
                .map(this::convertToTreeVO)
                .collect(java.util.stream.Collectors.toList());
        
        // 构建树形结构
        List<SysMenuTreeVO> result = buildTree(treeVOs, null);
        log.info("构建完成，返回 {} 个顶级菜单节点", result.size());
        
        return result;
    }

    /**
     * 将实体转换为TreeVO
     */
    private SysMenuTreeVO convertToTreeVO(SysMenu entity) {
        SysMenuTreeVO treeVO = new SysMenuTreeVO();
        treeVO.setId(entity.getId());
        treeVO.setMenuName(entity.getMenuName());
        treeVO.setMenuCode(entity.getMenuCode());
        treeVO.setParentId(entity.getParentId());
        treeVO.setMenuType(entity.getMenuType());
        treeVO.setPath(entity.getPath());
        treeVO.setComponent(entity.getComponent());
        treeVO.setRedirect(entity.getRedirect());
        treeVO.setIcon(entity.getIcon());
        treeVO.setTitle(entity.getTitle());
        treeVO.setIsHidden(entity.getIsHidden());
        treeVO.setIsCache(entity.getIsCache());
        treeVO.setIsAffix(entity.getIsAffix());
        treeVO.setPermissionCode(entity.getPermissionCode());
        treeVO.setSortOrder(entity.getSortOrder());
        return treeVO;
    }

    /**
     * 构建树形结构
     * 
     * @param allRecords 所有记录列表
     * @param parentId 父节点ID，null表示构建完整树
     * @return 树形结构列表
     */
    private List<SysMenuTreeVO> buildTree(List<SysMenuTreeVO> allRecords, Long parentId) {
        if (allRecords == null || allRecords.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        // 按父ID分组
        java.util.Map<Long, List<SysMenuTreeVO>> recordMap = allRecords.stream()
                .collect(java.util.stream.Collectors.groupingBy(record -> {
                    Long pid = record.getParentId();
                    return (pid == null || pid == 0L) ? 0L : pid;
                }));
        
        // 为每个节点设置子节点
        for (SysMenuTreeVO record : allRecords) {
            List<SysMenuTreeVO> children = recordMap.get(record.getId());
            if (children != null && !children.isEmpty()) {
                record.setChildren(children);
            }
        }
        
        // 如果指定了parentId，返回该父节点的子节点
        if (parentId != null) {
            return recordMap.getOrDefault(parentId, new java.util.ArrayList<>());
        }
        
        // 否则返回顶级节点（parentId为0或null的节点）
        return recordMap.getOrDefault(0L, new java.util.ArrayList<>());
    }

}
