package com.ruanzh.sys.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysApp;

/**
 * 应用元数据服务。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysAppService extends BaseService<SysApp> {

    /**
     * 按应用编码查询启用且未删除的应用。
     *
     * @param appCode 应用编码
     * @return 应用，不存在或已停用返回 null
     */
    SysApp getEnabledByCode(String appCode);
}
