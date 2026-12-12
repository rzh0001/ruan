package com.ruanzh.sys.service.biz;

import com.ruanzh.sys.entity.vo.ServerMonitorVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.RuntimeMXBean;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * 服务监控：采集 JVM、操作系统与磁盘的运行指标。
 *
 * <p>所有指标均通过 JDK 内置 MXBean / FileStore 获取，无外部依赖；任一指标采集失败
 * 均降级为 0，不影响其他指标与接口可用性。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class ServerMonitorService {

    private static final long MB = 1024L * 1024L;
    private static final long GB = 1024L * 1024L * 1024L;

    /**
     * 采集当前服务运行状态。
     *
     * @return 包含 CPU、内存、磁盘与 JVM 信息的视图对象，恒非 null
     */
    public ServerMonitorVO getServerMonitor() {
        java.lang.management.OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
        RuntimeMXBean runtimeBean = ManagementFactory.getRuntimeMXBean();
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();

        double systemCpuLoad = 0D;
        double processCpuLoad = 0D;
        long systemTotalMemoryGb = 0L;
        long systemFreeMemoryGb = 0L;
        if (osBean instanceof com.sun.management.OperatingSystemMXBean sunOsBean) {
            // MXBean 返回 0~1 的比例，VO/前端统一按 0~100 百分比处理。
            systemCpuLoad = percent(100D * sunOsBean.getSystemCpuLoad());
            processCpuLoad = percent(100D * sunOsBean.getProcessCpuLoad());
            long total = sunOsBean.getTotalPhysicalMemorySize();
            long free = sunOsBean.getFreePhysicalMemorySize();
            if (total > 0) {
                systemTotalMemoryGb = total / GB;
                systemFreeMemoryGb = Math.min(free, total) / GB;
            }
        }

        long heapCommitted = memoryBean.getHeapMemoryUsage().getCommitted();
        long heapUsed = memoryBean.getHeapMemoryUsage().getUsed();
        long heapMax = memoryBean.getHeapMemoryUsage().getMax();
        long jvmTotal = heapMax > 0 ? heapMax : heapCommitted;
        double jvmUsage = jvmTotal > 0 ? percent(100D * heapUsed / jvmTotal) : 0D;
        double systemUsage = systemTotalMemoryGb > 0
                ? percent(100D * (systemTotalMemoryGb - systemFreeMemoryGb) / systemTotalMemoryGb) : 0D;

        long diskTotalGb = 0L;
        long diskFreeGb = 0L;
        try {
            FileStore store = Files.getFileStore(Paths.get("."));
            diskTotalGb = store.getTotalSpace() / GB;
            diskFreeGb = store.getUsableSpace() / GB;
        } catch (IOException | SecurityException e) {
            log.warn("采集磁盘信息失败，磁盘指标按 0 返回: {}", e.getMessage());
        }
        double diskUsage = diskTotalGb > 0
                ? percent(100D * (diskTotalGb - diskFreeGb) / diskTotalGb) : 0D;

        return new ServerMonitorVO(
                osBean.getName(),
                osBean.getArch(),
                osBean.getVersion(),
                System.getProperty("java.version"),
                System.getProperty("java.vendor"),
                osBean.getAvailableProcessors(),
                systemCpuLoad,
                processCpuLoad,
                jvmTotal / MB,
                heapUsed / MB,
                heapMax / MB,
                jvmUsage,
                systemTotalMemoryGb,
                systemFreeMemoryGb,
                systemUsage,
                diskTotalGb,
                diskFreeGb,
                diskUsage,
                runtimeBean.getStartTime(),
                runtimeBean.getUptime() / 1000L
        );
    }

    /**
     * 将比率规整到 0-100，NaN/Infinity 视为 0。
     *
     * @param value 原始比率
     * @return 0-100 之间的百分比
     */
    private static double percent(double value) {
        if (!Double.isFinite(value)) {
            return 0D;
        }
        return Math.max(0D, Math.min(100D, value));
    }
}
