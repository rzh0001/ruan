package com.ruanzh.pm.constant;

import java.util.List;

/**
 * PM 模块 API Key 技术白名单 scope 常量（{@code @ApiScope} 的值，见 PM技术设计.md §6.6 映射表）。
 *
 * <p>scope 只表示「该 API Key 可调用此端点」的技术白名单，<b>不授予业务权限</b>；业务权限仍由
 * {@code @ApiKeyPermission}（系统域准入码，值取 {@link PmPermissionCodes}）与 Service 层按 projectId
 * 动态查的项目域权限码判定。集中定义避免注解里散落字面量（与 §6.6 表一一对应）：</p>
 * <ul>
 *     <li>{@link #READ}：只读端点（列表/详情/生效状态等）；</li>
 *     <li>{@link #WRITE}：任务写端点（任务/评论/改状态/标准/案例/Bad Case 写，阶段 2b）；</li>
 *     <li>{@link #ADMIN}：项目设置/计划/成员/状态字典写端点；</li>
 *     <li>{@link #PROJECT}：创建项目 / 删除项目端点（owner 专属动作另由 role_code=project_owner 校验）。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class PmApiScopes {

    /** 只读端点：列表 / 详情 / 状态字典读。 */
    public static final String READ = "pm:read";

    /** 任务写端点（任务/评论/改状态/标准/案例/Bad Case 写，阶段 2b）。 */
    public static final String WRITE = "pm:write";

    /** 项目设置 / 计划 / 成员 / 状态字典写端点。 */
    public static final String ADMIN = "pm:admin";

    /** 项目创建 / 项目删除端点。 */
    public static final String PROJECT = "pm:project";

    /** 内部上传端点 {@code POST /api/pm/upload} 的唯一上传 scope（复用 sys_file 存储，不建 sys_user_file 记录）。 */
    public static final String FILE_UPLOAD = "file:upload";

    /** 全部 PM scope（§6.6 映射表使用到的 5 个）。 */
    public static final List<String> ALL = List.of(READ, WRITE, ADMIN, PROJECT, FILE_UPLOAD);

    private PmApiScopes() {
    }
}
