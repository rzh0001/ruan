package com.ruanzh.sys.service.impl;
import com.ruanzh.context.SystemContext;
import java.util.UUID;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.SysRoleMenu;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.service.SysMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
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
public class SysMenuServiceImpl extends BaseServiceImpl<SysMenuMapper, SysMenu> implements SysMenuService {

    private final SysRoleMenuMapper sysRoleMenuMapper;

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
        
        List<SysMenu> allRecords = getMapper().selectListByQuery(queryWrapper);
        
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
        
        List<SysMenu> allRecords = getMapper().selectListByQuery(queryWrapper);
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
        if (entity.getParentId() != null) {
            SysMenu parent = getById(entity.getParentId());
            if (parent != null) {
                treeVO.setParentName(parent.getMenuName());
            }
        }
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
    private List<SysMenuTreeVO> buildTree(List<SysMenuTreeVO> allRecords, UUID parentId) {
        if (allRecords == null || allRecords.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        // 顶级菜单的 parentId 为 null，而 Collectors.groupingBy 不允许 null key（会抛 NPE）。
        // 用一个不可能与真实 UUID 冲突的全 0 UUID 作为根节点的哨兵 key。
        final UUID rootKey = new UUID(0L, 0L);

        // 按父ID分组（null 归到 rootKey）
        java.util.Map<UUID, List<SysMenuTreeVO>> recordMap = allRecords.stream()
                .collect(java.util.stream.Collectors.groupingBy(record ->
                        record.getParentId() == null ? rootKey : record.getParentId()));
        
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
        
        // 否则返回顶级节点（parentId 为 null 的菜单，归在 rootKey 下）
        return recordMap.getOrDefault(rootKey, new java.util.ArrayList<>());
    }

    /**
     * 删除菜单成功后软删其关联行：sys_role_menu（按 menu_id）。
     *
     * <p>逻辑删除是 UPDATE，外键 ON DELETE CASCADE 不触发，必须显式清理；
     * {@code deleteByQuery} 生成 {@code UPDATE ... SET deleted=1, delete_time=<毫秒> WHERE menu_id=? AND deleted=0}，
     * 与主表删除在同一事务（事务边界在 {@code BaseServiceImpl.deleteEntity}）。</p>
     */
    @Override
    public void deleteSuccess(SysMenu entity) {
        if (entity == null || entity.getId() == null) {
            return;
        }
        softDeleteMenuRelations(List.of(entity.getId()));
    }

    /** 批量删除菜单：按菜单 id 列表一次性 IN 软删其角色菜单关联行（同一事务）。 */
    @Override
    public void batchDeleteSuccess(List<SysMenu> entities) {
        if (entities == null || entities.isEmpty()) {
            return;
        }
        List<UUID> menuIds = entities.stream()
                .filter(java.util.Objects::nonNull)
                .map(SysMenu::getId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        softDeleteMenuRelations(menuIds);
    }

    /**
     * 软删指定菜单的 sys_role_menu 关联行。
     */
    private void softDeleteMenuRelations(List<UUID> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        // 关联清理是删除主表的内部副作用：统一绕过数据权限过滤（内部查询身份）。
        SystemContext.runAsInternal(() -> {
            // 按 id 列表一次性 IN 清理（1 条 UPDATE），避免逐 id 循环的 N 条 SQL。
            sysRoleMenuMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysRoleMenu::getMenuId).in(menuIds));
        });
    }

}
