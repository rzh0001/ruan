package com.ruanzh.job.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import com.ruanzh.job.entity.dto.RuntimeLogQueryDto;
import com.ruanzh.job.entity.vo.RuntimeLogVO;
import com.ruanzh.job.service.RuntimeLogService;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** 运行日志查看接口的路由与权限注解契约。 */
class RuntimeLogControllerContractTest {

    @Test
    void endpointsExposeThreeSegmentPermission() throws Exception {
        RequestMapping mapping = RuntimeLogController.class.getAnnotation(RequestMapping.class);
        assertArrayEquals(new String[]{"/api/job/runtime-log"}, mapping.value());

        Method view = RuntimeLogController.class.getMethod("view", RuntimeLogQueryDto.class);
        assertNotNull(view.getAnnotation(GetMapping.class));
        assertArrayEquals(new String[]{"job:jobLog:logView"},
                view.getAnnotation(SaCheckPermission.class).value());
        assertArrayEquals(new String[]{"admin"},
                view.getAnnotation(SaCheckRole.class).value());

        Method listFiles = RuntimeLogController.class.getMethod("listFiles");
        assertNotNull(listFiles.getAnnotation(GetMapping.class));
        assertArrayEquals(new String[]{"job:jobLog:logView"},
                listFiles.getAnnotation(SaCheckPermission.class).value());
        assertArrayEquals(new String[]{"admin"},
                listFiles.getAnnotation(SaCheckRole.class).value());
    }

    @Test
    void serviceContractAcceptsFileNameAndOffset() throws Exception {
        Method read = RuntimeLogService.class.getMethod("read",
                String.class, String.class, String.class, String.class, Integer.class, Long.class);
        assertSame(RuntimeLogVO.class, read.getReturnType(), "运行日志读取必须返回 RuntimeLogVO");
    }
}
