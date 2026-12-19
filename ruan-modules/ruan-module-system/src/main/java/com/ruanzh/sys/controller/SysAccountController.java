package com.ruanzh.sys.controller;

import com.ruanzh.util.PageUtils;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.vo.SysAccountVO;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.sys.service.biz.SysVoConverter;
import com.ruanzh.web.exception.BusinessException;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import java.util.Map;

import com.ruanzh.base.util.ExcelExportUtil;
import com.ruanzh.sys.entity.dto.SysAccountCreateDto;
import jakarta.servlet.http.HttpServletResponse;
import com.ruanzh.sys.entity.dto.SysAccountUpdateDto;
import com.ruanzh.sys.entity.dto.SysAccountQueryDto;
import jakarta.validation.Valid;

/**
 * 账户管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "账户管理接口")
@RequestMapping("/api/system/sys-account")
@RequiredArgsConstructor
public class SysAccountController {

    private final SysAccountService sysAccountService;
    private final SysAccountBizService sysAccountBizService;
    private final SysVoConverter sysVoConverter;

    /**
     * 创建账户
     *
     * @param createDto 账户创建参数
     * @return 创建的账户
     */
    @PostMapping
    @Operation(summary = "创建账户")
    @OperationLog(module = "账号管理", action = "创建", description = "新增系统账户")
    @SaCheckPermission("system:account:create")
    public SysAccountVO create(@Valid @RequestBody @Parameter(description = "账户创建参数")SysAccountCreateDto createDto) {
        SysAccount sysAccount = createDto.toEntity();
        return sysVoConverter.toAccountVO(sysAccountService.createEntity(sysAccount));
    }

    /**
     * 删除账户
     *
     * @param id 账户ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除账户")
    @OperationLog(module = "账号管理", action = "删除", description = "删除单个系统账户")
    @SaCheckPermission("system:account:delete")
    public boolean remove(@PathVariable @Parameter(description = "账户ID") UUID id) {
        return sysAccountService.deleteEntity(id);
    }

    /**
     * 批量删除账户
     *
     * @param ids 账户ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除账户")
    @OperationLog(module = "账号管理", action = "批量删除", description = "批量删除系统账户")
    @SaCheckPermission("system:account:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "账户ID列表") List<UUID> ids) {
        return sysAccountService.batchDeleteEntity(ids);
    }

    /**
     * 更新账户信息
     *
     * @param updateDto 账户更新参数
     * @return 更新后的账户
     */
    @PutMapping
    @Operation(summary = "更新账户信息")
    @OperationLog(module = "账号管理", action = "更新", description = "修改系统账户信息")
    @SaCheckPermission("system:account:update")
    public SysAccountVO update(@Valid @RequestBody @Parameter(description = "账户更新参数")SysAccountUpdateDto updateDto) {
        SysAccount existingSysAccount = sysAccountService.getById(updateDto.id());
        if (existingSysAccount == null) {
            throw new BusinessException("账户不存在");
        }
        SysAccount sysAccount = updateDto.toEntity(existingSysAccount);
        return sysVoConverter.toAccountVO(sysAccountService.updateEntity(sysAccount));
    }

    /**
     * 分页查询账户列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询账户列表")
    @SaCheckPermission("system:account:view")
    public Page<SysAccountVO> page(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        Page<SysAccount> page = PageUtils.of(queryDto.pageNum(), queryDto.pageSize());
        Page<SysAccount> result = sysAccountService.pageWithQuery(page, queryDto);
        return sysVoConverter.toAccountVOPage(result);
    }

    /**
     * 根据ID获取账户详情
     *
     * @param id 账户ID
     * @return 账户详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取账户详情")
    @SaCheckPermission("system:account:view")
    public SysAccountVO getInfo(@PathVariable @Parameter(description = "账户ID") UUID id) {
        return sysVoConverter.toAccountVO(sysAccountService.getEntityById(id));
    }

    /**
     * 获取账户列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 账户列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取账户列表")
    @SaCheckPermission("system:account:view")
    public List<SysAccountVO> list(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        List<SysAccount> list = sysAccountService.listWithQuery(queryDto);
        return sysVoConverter.toAccountVOList(list);
    }

    /**
     * 导出账户数据（Excel）
     *
     * @param queryDto 查询参数
     */
    @GetMapping("/export")
    @Operation(summary = "导出账户数据")
    @SaCheckPermission("system:account:export")
    public void export(@Parameter(description = "查询参数") SysAccountQueryDto queryDto,
                       HttpServletResponse response) {
        List<SysAccount> list = sysAccountService.exportData(queryDto);
        ExcelExportUtil.export(list, Map.of(
            "id", "账户ID",
            "loginName", "登录账号",
            "nickname", "昵称",
            "realName", "真实姓名",
            "email", "邮箱",
            "mobile", "手机号",
            "accountType", "账户类型",
            "status", "状态",
            "remark", "备注"
        ), "账户数据", response);
    }

    /**
     * 统计账户数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计账户数量")
    @SaCheckPermission("system:account:count")
    public long count(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        return sysAccountService.countWithQuery(queryDto);
    }

    /**
     * 检查登录名是否可用
     *
     * @param loginName 登录名
     * @return 是否可用
     */
    @GetMapping("/check-login-name")
    @Operation(summary = "检查登录名是否可用")
    @SaCheckPermission("system:account:view")
    public boolean checkLoginName(@RequestParam @Parameter(description = "登录名") String loginName) {
        return !sysAccountBizService.existsByLoginName(loginName);
    }

    /**
     * 检查邮箱是否可用
     *
     * @param email 邮箱地址
     * @return 是否可用
     */
    @GetMapping("/check-email")
    @Operation(summary = "检查邮箱是否可用")
    @SaCheckPermission("system:account:view")
    public boolean checkEmail(@RequestParam @Parameter(description = "邮箱地址") String email) {
        return !sysAccountBizService.existsByEmail(email);
    }


}
