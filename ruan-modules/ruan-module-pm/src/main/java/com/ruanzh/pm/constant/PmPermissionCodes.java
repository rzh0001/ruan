package com.ruanzh.pm.constant;

import java.util.List;

/**
 * PM 模块权限码常量（三段式 {@code pm:{资源}:{动作}}，全部展开、不用通配符）。
 *
 * <p>系统域（{@code scope=system} 角色持有，管全局动作/模块准入）：</p>
 * <ul>
 *     <li>{@link #MODULE_ACCESS}：进入项目管理模块、看自己参与的项目；</li>
 *     <li>{@link #PROJECT_CREATE}：创建项目（创建者自动成为该项目 owner）；</li>
 *     <li>{@link #PROJECT_MANAGE}：全局项目管理（读/改任意项目设置、介入任意项目成员管理；<b>不含删除项目</b>，
 *         删项目仅 owner 可做）；</li>
 * </ul>
 *
 * <p>项目域（{@code scope=project} 角色持有，管项目内动作；按 projectId 动态查）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class PmPermissionCodes {

    // ---------------- 系统域权限码（scope=system 角色持有；与 V28 种子一致） ----------------

    /** 进入项目管理模块、查看自己参与的项目。 */
    public static final String MODULE_ACCESS = "pm:module:access";

    /** 创建项目（创建者自动成为该项目 owner）。 */
    public static final String PROJECT_CREATE = "pm:project:create";

    /** 全局项目管理：读/改任意项目设置、介入任意项目成员管理；不含删除项目（仅 owner 可删）。 */
    public static final String PROJECT_MANAGE = "pm:project:manage";

    /** PM 系统域权限码集合（全部）。 */
    public static final List<String> SYSTEM_CODES = List.of(MODULE_ACCESS, PROJECT_CREATE, PROJECT_MANAGE);

    // ---------------- 项目域权限码（scope=project 角色持有；按 projectId 动态查） ----------------

    /** 任务-查看。 */
    public static final String TASK_READ = "pm:task:read";
    /** 任务-创建（可带初始验收标准/案例）。 */
    public static final String TASK_CREATE = "pm:task:create";
    /** 任务-评论（独立码，不与 create 共用）。 */
    public static final String TASK_COMMENT = "pm:task:comment";
    /** 任务-编辑（基础字段/改状态；状态自由编辑，无流程控制）。 */
    public static final String TASK_EDIT = "pm:task:edit";
    /** 任务-删除（逻辑删，保留活动流）。 */
    public static final String TASK_DELETE = "pm:task:delete";
    /** 任务-验收（勾选验收标准状态 pending/passed/failed；任务执行人另可凭本码推进自己被分派任务的状态）。 */
    public static final String TASK_VERIFY = "pm:task:verify";

    /** 验收标准-查看。 */
    public static final String STANDARD_READ = "pm:standard:read";
    /** 验收标准-创建。 */
    public static final String STANDARD_CREATE = "pm:standard:create";
    /** 验收标准-更新。 */
    public static final String STANDARD_UPDATE = "pm:standard:update";
    /** 验收标准-删除。 */
    public static final String STANDARD_DELETE = "pm:standard:delete";

    /** 测试案例-查看。 */
    public static final String CASE_READ = "pm:case:read";
    /** 测试案例-创建。 */
    public static final String CASE_CREATE = "pm:case:create";
    /** 测试案例-更新。 */
    public static final String CASE_UPDATE = "pm:case:update";
    /** 测试案例-删除。 */
    public static final String CASE_DELETE = "pm:case:delete";

    /** 附件-上传。 */
    public static final String ATTACHMENT_UPLOAD = "pm:attachment:upload";
    /** 附件-查看（受控下载端点）。 */
    public static final String ATTACHMENT_READ = "pm:attachment:read";
    /** 附件-删除。 */
    public static final String ATTACHMENT_DELETE = "pm:attachment:delete";

    /** Bad Case-查看/检索经验库。 */
    public static final String BADCASE_READ = "pm:badcase:read";
    /** Bad Case-创建。 */
    public static final String BADCASE_CREATE = "pm:badcase:create";
    /** Bad Case-更新（含沉淀 checklist）。 */
    public static final String BADCASE_UPDATE = "pm:badcase:update";
    /** Bad Case-删除。 */
    public static final String BADCASE_DELETE = "pm:badcase:delete";

    /** 成员-查看。 */
    public static final String MEMBER_READ = "pm:member:read";
    /** 成员-邀请/发起邀请。 */
    public static final String MEMBER_INVITE = "pm:member:invite";
    /** 成员-审批加入申请/同意邀请。 */
    public static final String MEMBER_APPROVE = "pm:member:approve";
    /** 成员-更新（改角色/发起 owner 转让）。 */
    public static final String MEMBER_UPDATE = "pm:member:update";
    /** 成员-移除。 */
    public static final String MEMBER_REMOVE = "pm:member:remove";

    /** 项目-查看（详情与列表；API Key 须指定 projectId）。 */
    public static final String PROJECT_READ = "pm:project:read";
    /** 项目-更新（项目设置，项目内）。 */
    public static final String PROJECT_UPDATE = "pm:project:update";

    /** 计划-查看。 */
    public static final String PLAN_READ = "pm:plan:read";
    /** 计划-创建。 */
    public static final String PLAN_CREATE = "pm:plan:create";
    /** 计划-更新。 */
    public static final String PLAN_UPDATE = "pm:plan:update";
    /** 计划-删除。 */
    public static final String PLAN_DELETE = "pm:plan:delete";

    /** 任务状态-查看（生效状态列表）。 */
    public static final String TASK_STATE_READ = "pm:task-state:read";

    /** 默认项目角色编码（固定，不可改/不可删）。 */
    public static final String ROLE_PROJECT_OWNER = "project_owner";
    /** 默认项目管理员编码。 */
    public static final String ROLE_PROJECT_ADMIN = "project_admin";
    /** 默认项目成员编码。 */
    public static final String ROLE_PROJECT_MEMBER = "project_member";

    /** 固定项目角色编码集合（不可改 role_code、不可删：owner 唯一/转让与权限矩阵依赖）。 */
    public static final List<String> FIXED_PROJECT_ROLE_CODES =
            List.of(ROLE_PROJECT_OWNER, ROLE_PROJECT_ADMIN, ROLE_PROJECT_MEMBER);

    /** 项目域权限码全集（除系统域 3 个外的全部 pm 码；含 V28 30 个 + V30 新增 3 个读码）。 */
    public static final List<String> PROJECT_CODES = List.of(
            TASK_READ, TASK_CREATE, TASK_COMMENT, TASK_EDIT, TASK_DELETE, TASK_VERIFY,
            STANDARD_READ, STANDARD_CREATE, STANDARD_UPDATE, STANDARD_DELETE,
            CASE_READ, CASE_CREATE, CASE_UPDATE, CASE_DELETE,
            ATTACHMENT_UPLOAD, ATTACHMENT_READ, ATTACHMENT_DELETE,
            BADCASE_READ, BADCASE_CREATE, BADCASE_UPDATE, BADCASE_DELETE,
            MEMBER_READ, MEMBER_INVITE, MEMBER_APPROVE, MEMBER_UPDATE, MEMBER_REMOVE,
            PROJECT_READ, PROJECT_UPDATE, PLAN_READ, PLAN_CREATE, PLAN_UPDATE, PLAN_DELETE,
            TASK_STATE_READ);

    /** 全部 PM 权限码（系统域 + 项目域）。 */
    public static final List<String> ALL_CODES = java.util.stream.Stream.concat(
            SYSTEM_CODES.stream(), PROJECT_CODES.stream()).toList();

    private PmPermissionCodes() {
    }
}
