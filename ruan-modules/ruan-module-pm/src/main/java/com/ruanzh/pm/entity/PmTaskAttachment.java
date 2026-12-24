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
 * 任务附件关联实体（表 {@code pm_task_attachment}，复用 {@code sys_file} 存储）。
 *
 * <p>挂到活动/任务/验收标准：{@code owner_type=activity|task|standard}；唯一键
 * {@code (owner_type, owner_id, file_id, delete_time)} 保证同 owner+file 不重复挂载。</p>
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
@Schema(description = "任务附件关联")
@Table("pm_task_attachment")
public class PmTaskAttachment extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 所属项目（冗余，用于项目维度数据权限）。 */
    @Schema(description = "所属项目")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID projectId;

    /** sys_file.id（复用文件存储/上传/去重）。 */
    @Schema(description = "sys_file.id")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID fileId;

    /** 挂载对象类型：activity|task|standard。 */
    @Schema(description = "挂载对象类型：activity|task|standard")
    private String ownerType;

    /** 活动 id 或任务 id 或验收标准 id。 */
    @Schema(description = "挂载对象ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID ownerId;
}
