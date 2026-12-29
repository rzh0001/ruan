package com.ruanzh.pm.contract;

import com.ruanzh.pm.controller.PmAttachmentController;
import com.ruanzh.pm.controller.PmProjectController;
import com.ruanzh.pm.controller.PmTaskController;
import com.ruanzh.pm.service.biz.PmProjectBizService;
import com.ruanzh.pm.service.biz.PmTaskActivityBizService;
import com.ruanzh.pm.service.biz.PmTaskAttachmentBizService;
import com.ruanzh.pm.service.biz.PmTaskBizService;
import com.ruanzh.web.config.GlobalExceptionHandler;
import com.ruanzh.web.config.GlobalResponseWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * PM 参数异常 HTTP 契约测试（真实 Controller + {@link GlobalExceptionHandler}）：
 * <ul>
 *     <li>上传缺少 multipart {@code file} 参数 → HTTP 400 + {@code body.code=400}；</li>
 *     <li>非 multipart 上传请求 → HTTP 400 + {@code body.code=400}；</li>
 *     <li>上传超限 → HTTP 413 + {@code body.code=413}（不被 {@code MultipartException} 处理器吞掉）；</li>
 *     <li>附件/项目/任务路径参数 UUID 非法 → HTTP 400 + {@code body.code=400}，不回显非法原值。</li>
 * </ul>
 */
class PmParameterErrorContractTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new PmAttachmentController(mock(PmTaskAttachmentBizService.class)),
                        new PmProjectController(mock(PmProjectBizService.class),
                                mock(com.ruanzh.pm.service.biz.PmProjectOverviewBizService.class)),
                        new PmTaskController(mock(PmTaskBizService.class), mock(PmTaskActivityBizService.class)),
                        new OversizedUploadProbeController())
                .setControllerAdvice(new GlobalExceptionHandler(), new GlobalResponseWrapper(new ObjectMapper()))
                .build();
    }

    @RestController
    static class OversizedUploadProbeController {
        @GetMapping("/api/pm/upload-size-probe")
        public void probe() throws MaxUploadSizeExceededException {
            throw new MaxUploadSizeExceededException(1024L);
        }
    }

    @Test
    void upload_missingMultipartFile_returnsHttp400() throws Exception {
        mockMvc.perform(multipart("/api/pm/upload").param("projectId", UUID.randomUUID().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(containsString("file")));
    }

    @Test
    void upload_nonMultipartRequest_returnsHttp400() throws Exception {
        mockMvc.perform(post("/api/pm/upload").param("projectId", UUID.randomUUID().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void upload_sizeExceeded_returnsHttp413_not400() throws Exception {
        mockMvc.perform(get("/api/pm/upload-size-probe"))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value(413))
                .andExpect(jsonPath("$.message").value("上传文件超出大小限制"));
    }

    @Test
    void invalidUuidPathVariable_returnsHttp400_withoutEchoingRawValue() throws Exception {
        mockMvc.perform(get("/api/pm/attachment/not-a-uuid/download"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(startsWith("参数格式不正确: ")))
                .andExpect(content().string(not(containsString("not-a-uuid"))));

        mockMvc.perform(get("/api/pm/project/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("参数格式不正确: id"))
                .andExpect(content().string(not(containsString("not-a-uuid"))));

        mockMvc.perform(put("/api/pm/task/not-a-uuid/status")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"done\",\"version\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("参数格式不正确: id"))
                .andExpect(content().string(not(containsString("not-a-uuid"))));
    }
}
