package com.ruanzh.sys.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysConfig;

import java.util.List;
import java.util.Map;

/**
 * 系统配置表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysConfigService extends BaseService<SysConfig> {

    /**
     * 根据模块和组获取配置列表
     *
     * @param module 模块名
     * @param group  配置组
     * @return 配置列表
     */
    List<SysConfig> getConfigsByModuleAndGroup(String module, String group);

    /**
     * 根据模块和组获取配置Map
     *
     * @param module 模块名
     * @param group  配置组
     * @return 配置Map，key为配置键，value为配置值
     */
    Map<String, String> getConfigMapByModuleAndGroup(String module, String group);

    /**
     * 根据模块、组和键获取配置值
     *
     * @param module 模块名
     * @param group  配置组
     * @param code   配置键
     * @return 配置值，如果不存在返回null
     */
    String getConfigValue(String module, String group, String code);

    /**
     * 根据模块、组和键获取配置值，如果不存在返回默认值
     *
     * @param module       模块名
     * @param group        配置组
     * @param code         配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    String getConfigValue(String module, String group, String code, String defaultValue);

    /**
     * 更新或插入配置
     *
     * @param module 模块名
     * @param group  配置组
     * @param code   配置键
     * @param value  配置值
     * @param remark 配置描述
     */
    void saveOrUpdateConfig(String module, String group, String code, String value, String remark);

    /**
     * 删除指定模块和组的所有配置
     *
     * @param module 模块名
     * @param group  配置组
     */
    void deleteConfigsByModuleAndGroup(String module, String group);
}