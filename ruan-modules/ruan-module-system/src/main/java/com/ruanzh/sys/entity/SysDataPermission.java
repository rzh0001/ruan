package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;

/**
 * 数据权限表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "数据权限表")
@Table("sys_data_permission")
public class SysDataPermission {

    /**
     * ID
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "ID")
    private Long id;

    /**
     * 用户ID
     */
    @Schema(description = "用户ID")
    private Long userId;

    /**
     * 数据类型（如：order, task等）
     */
    @Schema(description = "数据类型（如：order, task等）")
    private String dataType;

    /**
     * 数据ID
     */
    @Schema(description = "数据ID")
    private Long dataId;

    /**
     * 权限类型：1查看，2编辑，3删除
     */
    @Schema(description = "权限类型：1查看，2编辑，3删除")
    private Integer permissionType;

    /**
     * 分配人ID
     */
    @Schema(description = "分配人ID")
    private Long assignedBy;

    /**
     * 分配时间
     */
    @Schema(description = "分配时间")
    private LocalDateTime assignedTime;

    /**
     * 过期时间
     */
    @Schema(description = "过期时间")
    private LocalDateTime expireTime;

    /**
     * 状态：1有效，0无效
     */
    @Schema(description = "状态：1有效，0无效")
    private Integer status;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime created;

    /**
     * 创建人
     */
    @Schema(description = "创建人")
    private Long createdBy;

    /**
     * 判断权限是否有效
     * 
     * @return true if 有效
     */
    public boolean isValid() {
        // 检查状态
        if (!Integer.valueOf(1).equals(this.status)) {
            return false;
        }
        
        // 检查是否过期
        if (this.expireTime != null && this.expireTime.isBefore(LocalDateTime.now())) {
            return false;
        }
        
        return true;
    }

    /**
     * 判断是否已过期
     * 
     * @return true if 已过期
     */
    public boolean isExpired() {
        return this.expireTime != null && this.expireTime.isBefore(LocalDateTime.now());
    }

    /**
     * 判断是否为查看权限
     * 
     * @return true if 查看权限
     */
    public boolean isViewPermission() {
        return Integer.valueOf(1).equals(this.permissionType);
    }

    /**
     * 判断是否为编辑权限
     * 
     * @return true if 编辑权限
     */
    public boolean isEditPermission() {
        return Integer.valueOf(2).equals(this.permissionType);
    }

    /**
     * 判断是否为删除权限
     * 
     * @return true if 删除权限
     */
    public boolean isDeletePermission() {
        return Integer.valueOf(3).equals(this.permissionType);
    }

    /**
     * 设置权限过期
     */
    public void expire() {
        this.status = 0;
        this.expireTime = LocalDateTime.now();
    }

    /**
     * 延长权限有效期
     * 
     * @param days 延长天数
     */
    public void extendExpireTime(int days) {
        if (this.expireTime == null) {
            this.expireTime = LocalDateTime.now().plusDays(days);
        } else {
            this.expireTime = this.expireTime.plusDays(days);
        }
    }

}
