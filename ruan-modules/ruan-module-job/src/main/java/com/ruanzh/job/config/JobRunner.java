package com.ruanzh.job.config;

import com.ruanzh.job.service.JobInfoService;
import com.ruanzh.context.SystemContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.SchedulerException;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 任务调度初始化
 *
 * @author ruanzh
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JobRunner implements CommandLineRunner {

    private final JobInfoService jobInfoService;

    @Override
    public void run(String... args) {
        // 启动阶段加载 job_info 属于系统内部查询，显式放行数据权限
        SystemContext.runAsInternal(() -> {
            try {
                jobInfoService.init();
            } catch (SchedulerException e) {
                log.error("Quartz Init: Job initialization failed", e);
            }
        });
    }
}
