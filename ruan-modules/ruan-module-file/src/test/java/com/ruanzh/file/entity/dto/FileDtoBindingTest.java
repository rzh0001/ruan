package com.ruanzh.file.entity.dto;

import com.ruanzh.file.entity.SysFileConfig;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 遗留 Lombok class DTO 的 Jackson 反序列化与默认值语义（暂不批量改 record 的验证基线）：
 * class DTO 依赖无参构造 + 字段默认值（shareType=1、downloadLimit=0），改 record 需同步迁移这些语义。
 */
class FileDtoBindingTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void shareCreateDto_missingOptionalFieldsKeepClassDefaults() {
        UUID fileId = UUID.randomUUID();
        ShareCreateDto dto = mapper.readValue("{\"fileId\":\"" + fileId + "\"}", ShareCreateDto.class);

        assertEquals(fileId, dto.getFileId());
        assertEquals(1, dto.getShareType(), "缺省分享类型保持公开(1)");
        assertEquals(0, dto.getDownloadLimit(), "缺省下载次数限制保持 0(不限)");
        assertNull(dto.getPassword());
    }

    @Test
    void fileConfigCreateDto_deserializesAndMapsToEntityWithDefaults() {
        String json = "{\"configName\":\"minio-main\",\"storageType\":\"minio\",\"isDefault\":true,"
                + "\"bucket\":\"files\",\"enableThumbnail\":true}";
        FileConfigCreateDto dto = mapper.readValue(json, FileConfigCreateDto.class);

        SysFileConfig entity = dto.toEntity();
        assertEquals("minio-main", entity.getConfigName());
        assertEquals("minio", entity.getStorageType());
        assertEquals(Boolean.TRUE, entity.getIsDefault());
        assertEquals("files", entity.getBucket());
        assertEquals(Boolean.TRUE, entity.getEnableThumbnail());
        assertEquals(300, entity.getThumbnailWidth(), "未传缩略图宽保持 300 默认值");
        assertEquals(300, entity.getThumbnailHeight());
        assertEquals(0L, entity.getMaxFileSize());
    }
}
