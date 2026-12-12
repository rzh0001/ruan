package com.ruanzh.sys.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.ruanzh.base.BaseController;
import com.ruanzh.sys.entity.vo.ServerMonitorVO;
import com.ruanzh.sys.service.biz.ServerMonitorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 服务监控接口：仅管理员可查看。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "服务监控接口")
@RequestMapping("/api/system/monitor")
@RequiredArgsConstructor
public class ServerMonitorController extends BaseController {

    private final ServerMonitorService serverMonitorService;

    /**
     * 查询服务运行状态（CPU、内存、磁盘、JVM）。
     *
     * @return 服务运行状态
     */
    @GetMapping
    @Operation(summary = "查询服务运行状态")
    @SaCheckRole("admin")
    public ServerMonitorVO getMonitor() {
        return serverMonitorService.getServerMonitor();
    }
}
