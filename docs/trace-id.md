# 链路追踪编号（traceId）

## 结果态

- HTTP 请求由 `TraceIdFilter` 生成或透传 traceId，写入 MDC 键 `traceId` 与响应头 `X-Trace-Id`，响应结束后清理 MDC。
- `dev`、`test`、`prod` 的 console 与 file 日志 pattern 均包含 `[%X{traceId}]`，HTTP 与 Quartz 任务日志都可按 traceId 检索。
- Quartz 任务在 `AbstractQuartzJob.execute` 入口生成无横线 UUID 作为 traceId，写入 MDC；正常执行与异常执行两条路径都在 `finally` 中清理 MDC，避免线程池串味。
- `Result.TRACE_ID_KEY` 是 MDC、响应头与响应体共用的唯一常量；`TraceIdFilter.TRACE_ID_KEY` 复用该常量。
- `Result` 增加可选字段 `traceId`；`GlobalResponseWrapper` 对所有 `com.ruanzh` 包返回开启响应体包装，对已是 `Result` 的返回值只补充当前 MDC 的 traceId，不二次包装；没有 MDC 上下文时字段保持为空。
- 前端 `ApiResponse<T>` 增加可选 `traceId?: string`，兼容旧后端不返回该字段的场景。

## 验证

- `QuartzTraceIdTest` 验证任务执行期间 MDC 存在 32 位无横线 traceId，成功与异常执行后均已清理。
- `GlobalResponseWrapperTest` 验证已有 `Result` 会被注入 MDC 中的 traceId；MDC 为空时字段为 null。
- `ResultTest` 验证 `Result.TRACE_ID_KEY` 固定为 `traceId`。
