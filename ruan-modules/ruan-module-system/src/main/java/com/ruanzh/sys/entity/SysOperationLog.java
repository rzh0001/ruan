package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.base.UuidBinaryTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 操作审计日志实体。
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table("sys_operation_log")
@Schema(description = "操作审计日志")
public class SysOperationLog extends BaseEntity {

    /** 主键。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @com.mybatisflex.annotation.Column(typeHandler = UuidBinaryTypeHandler.class)
    @Schema(description = "主键")
    private UUID id;

    /** 业务模块。 */
    @Schema(description = "业务模块")
    private String module;

    /** 操作动作。 */
    @Schema(description = "操作动作")
    private String action;

    /** 操作描述。 */
    @Schema(description = "操作描述")
    private String description;

    /** 操作人 ID，未登录时为空。 */
    @com.mybatisflex.annotation.Column(typeHandler = UuidBinaryTypeHandler.class)
    @Schema(description = "操作人 ID")
    private UUID operatorId;

    /** 操作人名称，未登录时记“匿名”。 */
    @Schema(description = "操作人名称")
    private String operatorName;

    /** 请求方法（GET/POST/...）。 */
    @Schema(description = "请求方法")
    private String requestMethod;

    /** 请求 URL。 */
    @Schema(description = "请求 URL")
    private String requestUrl;

    /** 客户端 IP。 */
    @Schema(description = "客户端 IP")
    private String ip;

    /** 已脱敏的请求参数。 */
    @Schema(description = "已脱敏的请求参数")
    private String params;

    /** 执行耗时（毫秒）。 */
    @Schema(description = "执行耗时（毫秒）")
    private Long costMs;

    /** 执行状态：1 成功，0 失败。 */
    @Schema(description = "执行状态：1 成功 0 失败")
    private Integer status;

    /** 异常简要信息。 */
    @Schema(description = "异常简要信息")
    private String errorInfo;

    /** 操作发生时间。 */
    @Schema(description = "操作发生时间")
    private LocalDateTime operationTime;

    /** 认证方式：web=普通会话，apikey=API Key（见 API-Key认证-系统基建 §5）。 */
    @Schema(description = "认证方式：web/apikey")
    private String authType;

    /** API Key 公开标识（web 请求为 NULL）。 */
    @Schema(description = "API Key 公开标识")
    private String apiKey;

    /** 链路追踪号（MDC traceId）。 */
    @Schema(description = "链路追踪号")
    private String traceId;
}
