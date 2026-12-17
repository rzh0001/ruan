package com.ruanzh.job.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.entity.dto.JobStatusChangeReq;
import com.ruanzh.job.service.JobInfoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import java.lang.reflect.Method;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/** 定时任务操作端点的路由与权限注解契约。 */
@ExtendWith(MockitoExtension.class)
class JobInfoControllerOperationTest {

    @Mock
    private JobInfoService jobInfoService;

    private JobInfoController controller;

    @BeforeEach
    void setUp() {
        controller = new JobInfoController(jobInfoService);
    }

    private JobInfo job(UUID id) {
        JobInfo jobInfo = new JobInfo();
        jobInfo.setId(id);
        jobInfo.setJobName("sampleJob");
        jobInfo.setJobGroup("system");
        jobInfo.setStatus(0);
        return jobInfo;
    }

    @Test
    void run_exposesPostRunEndpointWithUpdatePermission() throws Exception {
        Method method = JobInfoController.class.getMethod("run", UUID.class);
        PostMapping mapping = method.getAnnotation(PostMapping.class);
        assertNotNull(mapping);
        assertArrayEquals(new String[]{"/{id}/run"}, mapping.value());
        SaCheckPermission permission = method.getAnnotation(SaCheckPermission.class);
        assertNotNull(permission);
        assertArrayEquals(new String[]{"job:jobInfo:update"}, permission.value());

        UUID id = UUID.randomUUID();
        assertTrue(controller.run(id));
        verify(jobInfoService).run(argThat(jobInfo -> id.equals(jobInfo.getId())));
    }

    @Test
    void pauseResumeAndChangeStatus_exposePostEndpointsWithUpdatePermission() throws Exception {
        UUID id = UUID.randomUUID();
        JobInfo persisted = job(id);

        Method pause = JobInfoController.class.getMethod("pause", UUID.class);
        assertArrayEquals(new String[]{"/{id}/pause"}, pause.getAnnotation(PostMapping.class).value());
        assertArrayEquals(new String[]{"job:jobInfo:update"}, pause.getAnnotation(SaCheckPermission.class).value());
        when(jobInfoService.getEntityById(id)).thenReturn(persisted);
        assertSame(persisted, controller.pause(id));
        verify(jobInfoService).pauseJob(persisted);

        Method resume = JobInfoController.class.getMethod("resume", UUID.class);
        assertArrayEquals(new String[]{"/{id}/resume"}, resume.getAnnotation(PostMapping.class).value());
        assertArrayEquals(new String[]{"job:jobInfo:update"}, resume.getAnnotation(SaCheckPermission.class).value());
        assertSame(persisted, controller.resume(id));
        verify(jobInfoService).resumeJob(persisted);

        Method changeStatus = JobInfoController.class.getMethod("changeStatus", UUID.class, JobStatusChangeReq.class);
        assertArrayEquals(new String[]{"/{id}/change-status"}, changeStatus.getAnnotation(PostMapping.class).value());
        assertArrayEquals(new String[]{"job:jobInfo:update"}, changeStatus.getAnnotation(SaCheckPermission.class).value());
        assertSame(persisted, controller.changeStatus(id, new JobStatusChangeReq(1)));
        verify(jobInfoService).changeStatus(argThat(jobInfo -> id.equals(jobInfo.getId()) && jobInfo.getStatus() == 1));
    }

    @Test
    void operationEndpointsDoNotReuseCrudHttpMethods() throws Exception {
        assertNoMappingAnnotation("run");
        assertNoMappingAnnotation("pause");
        assertNoMappingAnnotation("resume");
        Method changeStatus = JobInfoController.class.getMethod("changeStatus", UUID.class, JobStatusChangeReq.class);
        assertNull(changeStatus.getAnnotation(GetMapping.class), "changeStatus 不应使用 GetMapping");
        assertNull(changeStatus.getAnnotation(PutMapping.class), "changeStatus 不应使用 PutMapping");
        assertNull(changeStatus.getAnnotation(DeleteMapping.class), "changeStatus 不应使用 DeleteMapping");
    }

    private void assertNoMappingAnnotation(String methodName) throws Exception {
        Method method = JobInfoController.class.getMethod(methodName, UUID.class);
        assertNull(method.getAnnotation(GetMapping.class), methodName + " 不应使用 GetMapping");
        assertNull(method.getAnnotation(PutMapping.class), methodName + " 不应使用 PutMapping");
        assertNull(method.getAnnotation(DeleteMapping.class), methodName + " 不应使用 DeleteMapping");
    }
}
