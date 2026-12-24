package com.ruanzh.pm.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.base.UuidBinaryTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.UUID;

/**
 * 项目实体（表 {@code pm_project}）。
 *
 * <p>多项目隔离 + 编号前缀；{@code key} 为项目 KEY（工作项编号前缀，如 {@code PROJ}），
 * {@code num_seq} 为任务编号计数器（事务内自增分配 {@code num}）。逻辑删除 {@code deleted}/
 * {@code delete_time} 由 {@link BaseEntity} 提供；业务唯一键 {@code (key, delete_time)}。</p>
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
@Schema(description = "项目")
@Table("pm_project")
public class PmProject extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 项目 KEY（编号前缀，如 PROJ）。 */
    @Schema(description = "项目KEY，如PROJ（工作项编号前缀）")
    @Column(value = "key")
    private String key;

    /** 项目名称。 */
    @Schema(description = "项目名称")
    private String name;

    /** 项目描述。 */
    @Schema(description = "项目描述")
    private String description;

    /** 代码仓库地址指针（平台不托管代码）。 */
    @Schema(description = "代码仓库地址指针")
    private String repoUrl;

    /** 默认基线分支（如 master）。 */
    @Schema(description = "默认基线分支")
    private String baseBranch;

    /** 任务编号计数器（事务内自增分配 num）。 */
    @Schema(description = "任务编号计数器")
    private Integer numSeq;
}
