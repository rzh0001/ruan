package com.ruanzh.file.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户文件文件夹
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table("sys_file_folder")
public class SysFileFolder extends BaseEntity {

    @Id(keyType = KeyType.Auto)
    private Long id;

    /** 文件夹名称 */
    private String name;

    /** 所属用户 ID（0=系统级文件夹） */
    private Long userId;

    /** 父文件夹 ID（0=根目录） */
    private Long parentId;

    /** 排序号 */
    private Integer sortOrder;
}
