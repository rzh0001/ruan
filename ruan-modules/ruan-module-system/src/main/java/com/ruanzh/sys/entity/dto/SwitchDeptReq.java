package com.ruanzh.sys.entity.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

/**
 * 会话级切换当前部门请求参数（方案B）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
public class SwitchDeptReq {

    /** 要切换到的目标部门ID */
    @NotNull(message = "目标部门ID不能为空")
    private UUID deptId;
}
