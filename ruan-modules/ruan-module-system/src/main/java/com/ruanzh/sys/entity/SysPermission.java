package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 权限表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "权限表")
@Table("sys_permission")
public class SysPermission extends BaseEntity {

    /**
     * 权限ID
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "权限ID")
    private Long id;

    /**
     * 权限名称
     */
    @Schema(description = "权限名称")
    private String permissionName;

    /**
     * 权限编码
     */
    @Schema(description = "权限编码")
    private String permissionCode;

    /**
     * 权限类型：3接口权限
     */
    @Schema(description = "权限类型：3接口权限")
    private Integer permissionType;

    /**
     * 资源URL
     */
    @Schema(description = "资源URL")
    private String resourceUrl;

    /**
     * 请求方法：GET,POST,PUT,DELETE等
     */
    @Schema(description = "请求方法：GET,POST,PUT,DELETE等")
    private String requestMethod;

    /**
     * 权限描述
     */
    @Schema(description = "权限描述")
    private String description;

    /**
     * 显示顺序
     */
    @Schema(description = "显示顺序")
    private Integer sortOrder;

    /**
     * 状态：1正常，0停用
     */
    @Schema(description = "状态：1正常，0停用")
    private Integer status;

    /**
     * 获取权限类型枚举
     * 
     * @return 权限类型枚举
     */
    public com.ruanzh.sys.enums.PermissionTypeEnum getPermissionTypeEnum() {
        return com.ruanzh.sys.enums.PermissionTypeEnum.valueOf(this.permissionType);
    }

    /**
     * 设置权限类型
     * 
     * @param permissionTypeEnum 权限类型枚举
     */
    public void setPermissionTypeEnum(com.ruanzh.sys.enums.PermissionTypeEnum permissionTypeEnum) {
        this.permissionType = permissionTypeEnum != null ? permissionTypeEnum.getValue() : null;
    }

    /**
     * 判断是否为API权限
     * 
     * @return true if API权限
     */
    public boolean isApiPermission() {
        return com.ruanzh.sys.enums.PermissionTypeEnum.API.getValue().equals(this.permissionType);
    }

    /**
     * 判断是否匹配指定的URL和方法
     * 
     * @param url URL路径
     * @param method HTTP方法
     * @return true if 匹配
     */
    public boolean matches(String url, String method) {
        if (url == null || method == null) {
            return false;
        }
        
        // 检查HTTP方法是否匹配
        if (this.requestMethod != null && !this.requestMethod.equalsIgnoreCase(method)) {
            return false;
        }
        
        // 检查URL是否匹配（支持通配符 *）
        if (this.resourceUrl != null) {
            return matchesUrl(url, this.resourceUrl);
        }
        
        return false;
    }

    /**
     * URL匹配逻辑（支持通配符）
     * 
     * @param url 实际URL
     * @param pattern URL模式
     * @return true if 匹配
     */
    private boolean matchesUrl(String url, String pattern) {
        if (pattern.equals(url)) {
            return true;
        }
        
        // 支持 * 通配符
        if (pattern.contains("*")) {
            String regex = pattern.replace("*", ".*");
            return url.matches(regex);
        }
        
        return false;
    }

}
