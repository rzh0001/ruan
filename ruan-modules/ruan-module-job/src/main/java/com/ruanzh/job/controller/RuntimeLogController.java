package com.ruanzh.job.controller;

import java.util.List;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.job.entity.dto.RuntimeLogQueryDto;
import com.ruanzh.job.entity.vo.RuntimeLogFileVO;
import com.ruanzh.job.entity.vo.RuntimeLogVO;
import com.ruanzh.job.service.RuntimeLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 定时任务运行日志查看接口。读取后台日志文件正文，不写入 job_log 表。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "定时任务运行日志查看接口")
@RequestMapping("/api/job/runtime-log")
@RequiredArgsConstructor
public class RuntimeLogController {

    private final RuntimeLogService runtimeLogService;

    /**
     * 列出最近 7 天可读的日志文件（活动文件与归档文件）。
     *
     * @return 日志文件摘要列表
     */
    @GetMapping("/files")
    @Operation(summary = "列出可查看的运行日志文件")
    @SaCheckPermission("job:jobLog:logView")
    @SaCheckRole("admin")
    public List<RuntimeLogFileVO> listFiles() {
        return runtimeLogService.listFiles();
    }

    /**
     * 查看运行日志：历史模式不传 offset，实时模式传上次返回的 nextOffset 拉取增量。
     *
     * @param queryDto 日志查询参数
     * @return 脱敏后的日志内容
     */
    @GetMapping
    @Operation(summary = "查看定时任务运行日志正文")
    @SaCheckPermission("job:jobLog:logView")
    @SaCheckRole("admin")
    @OperationLog(module = "任务日志", action = "查看运行日志", description = "查看定时任务后台运行日志正文", recordParams = false)
    public RuntimeLogVO view(@Valid RuntimeLogQueryDto queryDto) {
        return runtimeLogService.read(queryDto.fileName(), queryDto.keyword(), queryDto.jobName(),
                queryDto.traceId(), queryDto.lineLimit(), queryDto.offset());
    }
}
