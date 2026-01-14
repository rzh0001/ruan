package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.service.SysMenuService;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.sys.entity.dto.SysMenuQueryDto;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.paginate.Page;
import org.springframework.beans.BeanUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
public class SysMenuServiceImpl implements SysMenuService {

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
     * 重写分页查询方法，按照树形结构排序
     */
    @Override
    public Page<SysMenu> pageWithQuery(Page<SysMenu> page, Object queryDto) {
        QueryWrapper queryWrapper = buildQueryWrapper((SysMenuQueryDto) queryDto);
        // 按照树形结构排序：先按父ID，再按排序字段，最后按ID
        queryWrapper.orderBy(SYS_MENU.PARENT_ID.asc(), SYS_MENU.SORT_ORDER.asc(), SYS_MENU.ID.asc());
        return sysMenuMapper.paginate(page, queryWrapper);
    }

    /**
     * 重写列表查询方法，按照树形结构排序
     */
    @Override
    public List<SysMenu> listWithQuery(Object queryDto) {
        QueryWrapper queryWrapper = buildQueryWrapper((SysMenuQueryDto) queryDto);
        // 按照树形结构排序：先按父ID，再按排序字段，最后按ID
        queryWrapper.orderBy(SYS_MENU.PARENT_ID.asc(), SYS_MENU.SORT_ORDER.asc(), SYS_MENU.ID.asc());
        return sysMenuMapper.selectListByQuery(queryWrapper);
    }

    /**
     * 构建查询条件
     */
    private QueryWrapper buildQueryWrapper(SysMenuQueryDto queryDto) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        
        if (queryDto != null) {
            // 菜单名称模糊查询
            if (queryDto.menuName() != null && !queryDto.menuName().trim().isEmpty()) {
                queryWrapper.and(SYS_MENU.MENU_NAME.like(queryDto.menuName()));
            }
            
            // 菜单编码模糊查询
            if (queryDto.menuCode() != null && !queryDto.menuCode().trim().isEmpty()) {
                queryWrapper.and(SYS_MENU.MENU_CODE.like(queryDto.menuCode()));
            }
            
            // 菜单标题模糊查询
            if (queryDto.title() != null && !queryDto.title().trim().isEmpty()) {
                queryWrapper.and(SYS_MENU.TITLE.like(queryDto.title()));
            }
            
            // 权限标识模糊查询
            if (queryDto.permissionCode() != null && !queryDto.permissionCode().trim().isEmpty()) {
                queryWrapper.and(SYS_MENU.PERMISSION_CODE.like(queryDto.permissionCode()));
            }
            
            // 父菜单ID精确查询
            if (queryDto.parentId() != null) {
                queryWrapper.and(SYS_MENU.PARENT_ID.eq(queryDto.parentId()));
            }
            
            // 状态精确查询
            if (queryDto.status() != null) {
                queryWrapper.and(SYS_MENU.STATUS.eq(queryDto.status()));
            }
        }
        
        return queryWrapper;
    }

    @Override
    public List<String> getUserPermissions(Long userId) {
        try {
            // TODO: 实现获取用户权限的逻辑
            // 这里需要根据用户ID查询用户拥有的菜单权限
            // 可能需要关联用户角色、角色菜单等表
            log.debug("获取用户权限: userId={}", userId);
            return new ArrayList<>();
        } catch (Exception e) {
            log.error("获取用户权限失败: userId={}", userId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<SysMenu> getUserMenuTree(Long userId) {
        try {
            // TODO: 实现获取用户菜单树的逻辑
            // 这里需要根据用户ID查询用户可访问的菜单，并构建树形结构
            log.debug("获取用户菜单树: userId={}", userId);
            return new ArrayList<>();
        } catch (Exception e) {
            log.error("获取用户菜单树失败: userId={}", userId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public void refreshUserMenuCache(Long userId) {
        try {
            // TODO: 实现刷新用户菜单缓存的逻辑
            // 这里可以清除Redis缓存或其他缓存机制
            log.debug("刷新用户菜单缓存: userId={}", userId);
        } catch (Exception e) {
            log.error("刷新用户菜单缓存失败: userId={}", userId, e);
        }
    }

    @Override
    public List<SysMenuTreeVO> getMenuTree() {
        try {
            // 查询所有启用的菜单，按排序字段排序
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .where(SYS_MENU.STATUS.eq(1))
                    .orderBy(SYS_MENU.SORT_ORDER.asc(), SYS_MENU.ID.asc());
            
            List<SysMenu> allMenus = sysMenuMapper.selectListByQuery(queryWrapper);
            
            // 转换为TreeVO
            List<SysMenuTreeVO> menuVOs = allMenus.stream()
                    .map(this::convertToTreeVO)
                    .collect(Collectors.toList());
            
            // 构建树形结构
            return buildMenuTree(menuVOs);
        } catch (Exception e) {
            log.error("获取菜单树形结构失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 将SysMenu转换为SysMenuTreeVO
     */
    private SysMenuTreeVO convertToTreeVO(SysMenu menu) {
        SysMenuTreeVO treeVO = new SysMenuTreeVO();
        BeanUtils.copyProperties(menu, treeVO);
        return treeVO;
    }

    /**
     * 构建菜单树形结构
     */
    private List<SysMenuTreeVO> buildMenuTree(List<SysMenuTreeVO> allMenus) {
        // 按父ID分组
        Map<Long, List<SysMenuTreeVO>> menuMap = allMenus.stream()
                .collect(Collectors.groupingBy(menu -> menu.getParentId() == null ? 0L : menu.getParentId()));
        
        // 为每个菜单设置子菜单
        for (SysMenuTreeVO menu : allMenus) {
            List<SysMenuTreeVO> children = menuMap.get(menu.getId());
            if (children != null && !children.isEmpty()) {
                menu.setChildren(children);
            }
        }
        
        // 返回顶级菜单（parentId为0或null的菜单）
        return menuMap.getOrDefault(0L, new ArrayList<>());
    }
}
