package com.ruanzh.job.controller;

import com.ruanzh.job.entity.dto.JobInfoCreateDto;
import com.ruanzh.job.entity.dto.JobInfoUpdateDto;
import com.ruanzh.job.service.JobInfoService;
import com.ruanzh.web.config.GlobalExceptionHandler;
import com.ruanzh.web.config.GlobalResponseWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 非法 cron 必须通过 DTO 的 Bean Validation 链路返回参数错误。 */
class JobInfoCronValidationTest {

    private MockMvc mockMvc;
    private JobInfoService jobInfoService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        jobInfoService = mock(JobInfoService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new JobInfoController(jobInfoService))
                .setControllerAdvice(new GlobalExceptionHandler(), new GlobalResponseWrapper(objectMapper))
                .build();
    }

    @Test
    void create_rejectsInvalidCronByBeanValidation() throws Exception {
        JobInfoCreateDto request = new JobInfoCreateDto("任务", "system", "demo.task", null,
                "0 60 * * * ?", 1, 0, 0, null);

        mockMvc.perform(post("/api/job/job-info")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("cronExpression")));

        verify(jobInfoService, never()).createEntity(any());
    }

    @Test
    void update_rejectsInvalidCronByBeanValidation() throws Exception {
        JobInfoUpdateDto request = new JobInfoUpdateDto(UUID.randomUUID(), "任务", "system", "demo.task", null,
                "0 0/999999999999999999999 * * * ?", 1, 0, 0, null);

        mockMvc.perform(put("/api/job/job-info")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("cronExpression")));

        verify(jobInfoService, never()).updateEntity(any());
    }
}
