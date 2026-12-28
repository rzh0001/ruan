package com.ruanzh.sys.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import java.util.List;
import java.util.UUID;

/**
 * 菜单表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysMenuService extends BaseService<SysMenu> {

    /**
     * 获取树形结构数据
     *
     * @return 树形结构列表
     */
    List<SysMenuTreeVO> getTree();

    /**
     * 获取指定应用的菜单树（管理端）。
     *
     * @param appId 归属应用ID；null 表示全部应用
     * @return 树形结构列表
     */
    List<SysMenuTreeVO> getTree(UUID appId);

    /**
     * 获取导航菜单树形结构（前端导航用）
     * 只返回启用状态的菜单项，用于前端导航显示
     *
     * @return 导航菜单树形结构列表
     * @deprecated 不按应用隔离，仅保留兼容/旧测试使用；新调用统一走
     *             {@link #getNavigationTreeByAppId(UUID)}
     */
    @Deprecated
    List<SysMenuTreeVO> getNavigationTree();

    /**
     * 获取当前用户在某应用下可见的导航菜单树。
     *
     * @param appId 归属应用ID
     * @return 可见菜单树，无登录态或应用不存在时返回空列表
     */
    List<SysMenuTreeVO> getNavigationTreeByAppId(UUID appId);

}
