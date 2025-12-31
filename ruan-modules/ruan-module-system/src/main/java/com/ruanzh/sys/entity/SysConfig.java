package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 系统配置表 实体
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
@Schema(description = "系统配置表")
@Table("sys_config")
public class SysConfig extends BaseEntity {

    /**
     * 主键ID
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 模块
     */
    @Schema(description = "模块")
    private String module;

    /**
     * 配置组
     */
    @Schema(description = "配置组")
    private String group;

    /**
     * 键
     */
    @Schema(description = "键")
    private String code;

    /**
     * 值
     */
    @Schema(description = "值")
    private String value;

    /**
     * 描述
     */
    @Schema(description = "描述")
    private String remark;

}