package com.ruanzh.dev.controller;

import com.ruanzh.dev.entity.dto.GenerationOptions;
import com.ruanzh.dev.entity.dto.GenerationResult;
import com.ruanzh.dev.service.CodeGenerationEngine;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * 代码生成API控制器测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
class CodeGenerationApiControllerTest {

    @Mock
    private CodeGenerationEngine codeGenerationEngine;

    @InjectMocks
    private CodeGenerationApiController controller;

    private GenerationOptions defaultOptions;
    private GenerationResult successResult;
    private Map<String, String> previewData;

    @BeforeEach
    void setUp() {
        defaultOptions = GenerationOptions.createDefault();
        
        successResult = new GenerationResult();
        successResult.setSuccess(true);
        successResult.setTableName("test_table");
        successResult.setMessage("生成成功");
        
        previewData = new HashMap<>();
        previewData.put("TestEntity.java", "public class TestEntity {}");
        previewData.put("TestController.java", "public class TestController {}");
    }

    @Test
    void testPreviewCode_Success() {
        // Given
        Long configId = 1L;
        when(codeGenerationEngine.previewCode(eq(configId), any(GenerationOptions.class)))
                .thenReturn(previewData);

        // When
        Result<Map<String, String>> result = controller.previewCode(configId, null);

        // Then
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertNotNull(result.getData());
        assertEquals(2, result.getData().size());
        assertTrue(result.getData().containsKey("TestEntity.java"));
        assertTrue(result.getData().containsKey("TestController.java"));
    }

    @Test
    void testPreviewCode_WithOptions() {
        // Given
        Long configId = 1L;
        GenerationOptions options = new GenerationOptions();
        options.setGenEntity(true);
        options.setGenController(false);
        
        Map<String, String> limitedPreview = new HashMap<>();
        limitedPreview.put("TestEntity.java", "public class TestEntity {}");
        
        when(codeGenerationEngine.previewCode(eq(configId), eq(options)))
                .thenReturn(limitedPreview);

        // When
        Result<Map<String, String>> result = controller.previewCode(configId, options);

        // Then
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertNotNull(result.getData());
        assertEquals(1, result.getData().size());
        assertTrue(result.getData().containsKey("TestEntity.java"));
    }

    @Test
    void testPreviewCode_Exception() {
        // Given
        Long configId = 1L;
        when(codeGenerationEngine.previewCode(eq(configId), any(GenerationOptions.class)))
                .thenThrow(new RuntimeException("预览失败"));

        // When
        Result<Map<String, String>> result = controller.previewCode(configId, null);

        // Then
        assertNotNull(result);
        assertEquals(500, result.getCode());
        assertTrue(result.getMessage().contains("预览代码失败"));
    }

    @Test
    void testGenerateCode_Success() {
        // Given
        Long configId = 1L;
        when(codeGenerationEngine.generateCode(eq(configId), any(GenerationOptions.class)))
                .thenReturn(successResult);

        // When
        Result<GenerationResult> result = controller.generateCode(configId, null);

        // Then
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertNotNull(result.getData());
        assertTrue(result.getData().isSuccess());
        assertEquals("test_table", result.getData().getTableName());
    }

    @Test
    void testGenerateCode_Failure() {
        // Given
        Long configId = 1L;
        GenerationResult failureResult = new GenerationResult();
        failureResult.setSuccess(false);
        failureResult.setMessage("生成失败");
        
        when(codeGenerationEngine.generateCode(eq(configId), any(GenerationOptions.class)))
                .thenReturn(failureResult);

        // When
        Result<GenerationResult> result = controller.generateCode(configId, null);

        // Then
        assertNotNull(result);
        assertEquals(500, result.getCode());
        assertTrue(result.getMessage().contains("生成失败"));
    }

    @Test
    void testGetDefaultOptions() {
        // When
        Result<GenerationOptions> result = controller.getDefaultOptions();

        // Then
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertNotNull(result.getData());
        assertTrue(result.getData().isGenEntity());
        assertTrue(result.getData().isGenController());
        assertTrue(result.getData().isGenService());
        assertTrue(result.getData().isGenMapper());
        assertTrue(result.getData().isGenDto());
        assertFalse(result.getData().isGenFrontend());
    }
}