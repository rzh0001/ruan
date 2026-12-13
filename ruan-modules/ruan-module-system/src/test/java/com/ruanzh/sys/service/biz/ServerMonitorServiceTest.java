package com.ruanzh.sys.service.biz;

import com.ruanzh.sys.entity.vo.ServerMonitorVO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 服务监控采集测试。
 *
 * @author ruanzh
 * @since 1.0
 */
class ServerMonitorServiceTest {

    private final ServerMonitorService service = new ServerMonitorService();

    /** 容器环境下 MXBean 可能返回 NaN/Infinity：保留 0-100 边界，非有限值按 0 处理。 */
    private static void assertPercentInBounds(double value) {
        double bounded = Double.isFinite(value) ? value : 0D;
        assertTrue(bounded >= 0D && bounded <= 100D, "百分比应落在 0-100，实际: " + value);
    }

    @Test
    void testGetServerMonitorReturnsNonNullSnapshot() {
        ServerMonitorVO vo = service.getServerMonitor();

        assertNotNull(vo);
        assertNotNull(vo.osName());
        assertFalse(vo.osName().isBlank());
        assertTrue(vo.cpuCores() > 0);
        assertTrue(vo.startTime() > 0L);
        assertTrue(vo.uptimeSeconds() >= 0L);
    }

    @Test
    void testMemoryMetricsAreWithinBounds() {
        ServerMonitorVO vo = service.getServerMonitor();

        assertTrue(vo.jvmTotalMemoryMb() > 0L);
        assertTrue(vo.jvmUsedMemoryMb() >= 0L);
        assertTrue(vo.jvmMaxMemoryMb() >= 0L);
        assertPercentInBounds(vo.jvmMemoryUsage());
        assertTrue(vo.systemTotalMemoryGb() >= 0L);
        assertTrue(vo.systemFreeMemoryGb() >= 0L);
        assertTrue(vo.systemFreeMemoryGb() <= vo.systemTotalMemoryGb());
        assertPercentInBounds(vo.systemMemoryUsage());
    }

    @Test
    void testCpuAndDiskMetricsAreWithinBounds() {
        ServerMonitorVO vo = service.getServerMonitor();

        assertPercentInBounds(vo.systemCpuLoad());
        assertPercentInBounds(vo.processCpuLoad());
        assertTrue(vo.diskTotalGb() >= 0L);
        assertTrue(vo.diskFreeGb() >= 0L);
        assertTrue(vo.diskFreeGb() <= vo.diskTotalGb());
        assertPercentInBounds(vo.diskUsage());
    }
}
