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
 * 测试案例实体（表 {@code pm_task_case}，绑定某条验收标准）。
 *
 * <p>一条测试案例挂 {@code standard_id}；状态 {@code pending|passed|failed}。</p>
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
@Schema(description = "测试案例")
@Table("pm_task_case")
public class PmTaskCase extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 所属项目（冗余，用于项目维度数据权限）。 */
    @Schema(description = "所属项目")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID projectId;

    /** 所属验收标准。 */
    @Schema(description = "所属验收标准")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID standardId;

    /** 测试案例描述。 */
    @Schema(description = "测试案例描述")
    private String content;

    /** 案例状态：pending|passed|failed。 */
    @Schema(description = "案例状态：pending|passed|failed")
    private String status;
}
