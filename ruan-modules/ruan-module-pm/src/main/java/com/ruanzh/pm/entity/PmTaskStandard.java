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
 * 验收标准实体（表 {@code pm_task_standard}）。
 *
 * <p>一条验收标准挂 {@code task_id}；状态 {@code pending|passed|failed}。</p>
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
@Schema(description = "验收标准")
@Table("pm_task_standard")
public class PmTaskStandard extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 所属项目（冗余，用于项目维度数据权限）。 */
    @Schema(description = "所属项目")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID projectId;

    /** 所属任务。 */
    @Schema(description = "所属任务")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID taskId;

    /** 验收条件描述。 */
    @Schema(description = "验收条件描述")
    private String content;

    /** 验收状态：pending|passed|failed。 */
    @Schema(description = "验收状态：pending|passed|failed")
    private String status;
}
