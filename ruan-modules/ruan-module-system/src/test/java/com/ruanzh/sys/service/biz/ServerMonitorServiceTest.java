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
        assertTrue(vo.jvmMemoryUsage() >= 0D && vo.jvmMemoryUsage() <= 100D);
        assertTrue(vo.systemTotalMemoryGb() >= 0L);
        assertTrue(vo.systemFreeMemoryGb() >= 0L);
        assertTrue(vo.systemFreeMemoryGb() <= vo.systemTotalMemoryGb());
        assertTrue(vo.systemMemoryUsage() >= 0D && vo.systemMemoryUsage() <= 100D);
    }

    @Test
    void testCpuAndDiskMetricsAreWithinBounds() {
        ServerMonitorVO vo = service.getServerMonitor();

        assertTrue(vo.systemCpuLoad() >= 0D && vo.systemCpuLoad() <= 100D);
        assertTrue(vo.processCpuLoad() >= 0D && vo.processCpuLoad() <= 100D);
        assertTrue(vo.diskTotalGb() >= 0L);
        assertTrue(vo.diskFreeGb() >= 0L);
        assertTrue(vo.diskFreeGb() <= vo.diskTotalGb());
        assertTrue(vo.diskUsage() >= 0D && vo.diskUsage() <= 100D);
    }
}
