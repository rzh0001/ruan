package com.ruanzh.file.controller;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.file.entity.dto.FileConfigCreateDto;
import com.ruanzh.file.entity.dto.FileConfigQueryDto;
import com.ruanzh.file.entity.dto.FileConfigUpdateDto;
import com.ruanzh.file.entity.vo.FileConfigVO;
import com.ruanzh.file.service.impl.SysFileConfigServiceImpl;
import cn.dev33.satoken.annotation.SaCheckPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 文件存储配置管理
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@RequestMapping("/api/file/sys-file-config")
@Tag(name = "文件存储配置管理")
@RequiredArgsConstructor
public class FileConfigController {

    private final SysFileConfigServiceImpl configService;

    @GetMapping("/page")
    @Operation(summary = "分页查询存储配置")
    @SaCheckPermission("file:config:view")
    public Page<SysFileConfig> page(FileConfigQueryDto dto) {
        return configService.page(dto);
    }

    @GetMapping("/list")
    @Operation(summary = "获取所有启用的存储配置")
    @SaCheckPermission("file:config:view")
    public List<FileConfigVO> list() {
        // 安全视图：禁止把 accessKey / secretKey 序列化给前端。
        return configService.listEnabled().stream().map(FileConfigVO::from).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取配置详情")
    @SaCheckPermission("file:config:view")
    public FileConfigVO getInfo(@PathVariable UUID id) {
        return FileConfigVO.from(configService.getEntityById(id));
    }

    @PostMapping
    @Operation(summary = "新增存储配置")
    @SaCheckPermission("file:config:create")
    public SysFileConfig create(@Valid @RequestBody FileConfigCreateDto dto) {
        return configService.createEntity(dto.toEntity());
    }

    @PutMapping
    @Operation(summary = "更新存储配置")
    @SaCheckPermission("file:config:update")
    public SysFileConfig update(@Valid @RequestBody FileConfigUpdateDto dto) {
        return configService.updateEntity(dto.toEntity(configService.getEntityById(dto.getId())));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除存储配置")
    @SaCheckPermission("file:config:delete")
    public boolean delete(@PathVariable UUID id) {
        return configService.deleteEntity(id);
    }
}
