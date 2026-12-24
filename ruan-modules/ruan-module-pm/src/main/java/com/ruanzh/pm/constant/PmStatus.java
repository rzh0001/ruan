package com.ruanzh.pm.constant;

/**
 * PM 模块业务状态/枚举码常量（字符串 code 存库；文案/颜色从 {@code pm_task_state} 读，前端不硬编码）。
 *
 * <p>状态可配置、无流程控制：{@code pm_task.status} 只校验 code 属于该项目生效状态集合，
 * 不做状态机、不做迁移校验、不做 DoD 门禁（PM技术设计.md §3）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class PmStatus {

    /** 任务/标准/案例默认状态：待规划 / pending。 */
    public static final String BACKLOG = "backlog";
    /** 待办。 */
    public static final String TODO = "todo";
    /** 设计中（含设计评审）。 */
    public static final String DESIGNING = "designing";
    /** 开发中。 */
    public static final String DEVELOPING = "developing";
    /** 评审中。 */
    public static final String REVIEWING = "reviewing";
    /** 测试中。 */
    public static final String TESTING = "testing";
    /** 发布中。 */
    public static final String DEPLOYING = "deploying";
    /** 验收中。 */
    public static final String VERIFYING = "verifying";
    /** 阻塞。 */
    public static final String BLOCKED = "blocked";
    /** 已完成。 */
    public static final String DONE = "done";
    /** 已关闭。 */
    public static final String CLOSED = "closed";

    /** 验收标准/测试案例状态：待验证。 */
    public static final String PENDING = "pending";
    /** 验收标准/测试案例状态：通过。 */
    public static final String PASSED = "passed";
    /** 验收标准/测试案例状态：未通过。 */
    public static final String FAILED = "failed";

    /** 任务类型：epic。 */
    public static final String TYPE_EPIC = "epic";
    /** 任务类型：story。 */
    public static final String TYPE_STORY = "story";
    /** 任务类型：task。 */
    public static final String TYPE_TASK = "task";
    /** 任务类型：bug。 */
    public static final String TYPE_BUG = "bug";
    /** 任务类型：subtask。 */
    public static final String TYPE_SUBTASK = "subtask";

    /** 活动操作类型：评论。 */
    public static final String OP_COMMENT = "comment";
    /** 活动操作类型：附件。 */
    public static final String OP_ATTACHMENT = "attachment";
    /** 活动操作类型：编辑（字段 diff，metadata 记 field/from/to）。 */
    public static final String OP_EDIT = "edit";
    /** 活动操作类型：系统事件。 */
    public static final String OP_SYSTEM = "system";

    /** 附件挂载对象：活动。 */
    public static final String OWNER_ACTIVITY = "activity";
    /** 附件挂载对象：任务。 */
    public static final String OWNER_TASK = "task";
    /** 附件挂载对象：验收标准。 */
    public static final String OWNER_STANDARD = "standard";

    /** 状态类别：待处理。 */
    public static final String CATEGORY_TODO = "todo";
    /** 状态类别：进行中。 */
    public static final String CATEGORY_ACTIVE = "active";
    /** 状态类别：已完成。 */
    public static final String CATEGORY_DONE = "done";

    /** 计划状态：待开始（默认）。 */
    public static final String PLAN_PLANNED = "planned";
    /** 计划状态：进行中。 */
    public static final String PLAN_ACTIVE = "active";
    /** 计划状态：已关闭。 */
    public static final String PLAN_CLOSED = "closed";

    /** 计划状态合法值正则（由 {@link #PLAN_PLANNED}/{@link #PLAN_ACTIVE}/{@link #PLAN_CLOSED} 常量拼接，单一来源）。 */
    public static final String PLAN_STATUS_REGEX = PLAN_PLANNED + "|" + PLAN_ACTIVE + "|" + PLAN_CLOSED;

    /** 任务状态类别合法值正则（由 {@link #CATEGORY_TODO}/{@link #CATEGORY_ACTIVE}/{@link #CATEGORY_DONE} 常量拼接，单一来源）。 */
    public static final String STATE_CATEGORY_REGEX = CATEGORY_TODO + "|" + CATEGORY_ACTIVE + "|" + CATEGORY_DONE;

    // ---------------- 申请/邀请（pm_project_member_manage） ----------------

    /** 加入申请/邀请类型：申请加入（申请人发起 → 项目 admin/owner 审批）。 */
    public static final String JOIN_TYPE_APPLY = "apply";
    /** 加入申请/邀请类型：邀请加入（项目 admin/owner 发起 → 被邀请人同意）。 */
    public static final String JOIN_TYPE_INVITE = "invite";
    /** 申请/邀请类型合法值正则。 */
    public static final String JOIN_TYPE_REGEX = JOIN_TYPE_APPLY + "|" + JOIN_TYPE_INVITE;

    /** 申请/邀请状态：待处理（同一 account+project 仅一条 pending）。 */
    public static final String JOIN_STATUS_PENDING = "pending";
    /** 申请/邀请状态：已通过。 */
    public static final String JOIN_STATUS_APPROVED = "approved";
    /** 申请/邀请状态：已拒绝。 */
    public static final String JOIN_STATUS_REJECTED = "rejected";
    /** 申请/邀请状态：已过期（到期懒判定置位）。 */
    public static final String JOIN_STATUS_EXPIRED = "expired";
    /** 审批/同意决定可选的终态（approved|rejected；expired 由系统懒判定置位，不可由请求指定）。 */
    public static final String JOIN_DECISION_STATUS_REGEX = JOIN_STATUS_APPROVED + "|" + JOIN_STATUS_REJECTED;

    // ---------------- Bad Case（pm_bad_case） ----------------

    /** Bad Case 来源端：前端。 */
    public static final String BADCASE_SOURCE_FRONTEND = "frontend";
    /** Bad Case 来源端：后端。 */
    public static final String BADCASE_SOURCE_BACKEND = "backend";
    /** Bad Case 来源端：客户端。 */
    public static final String BADCASE_SOURCE_CLIENT = "client";
    /** Bad Case 来源端：文档。 */
    public static final String BADCASE_SOURCE_DOCS = "docs";
    /** Bad Case 来源端：测试。 */
    public static final String BADCASE_SOURCE_TEST = "test";
    /** Bad Case 来源端：其它。 */
    public static final String BADCASE_SOURCE_OTHER = "other";
    /** Bad Case 来源端合法值正则（source 必填）。 */
    public static final String BADCASE_SOURCE_REGEX = BADCASE_SOURCE_FRONTEND + "|" + BADCASE_SOURCE_BACKEND
            + "|" + BADCASE_SOURCE_CLIENT + "|" + BADCASE_SOURCE_DOCS + "|" + BADCASE_SOURCE_TEST + "|" + BADCASE_SOURCE_OTHER;

    /** Bad Case 分类：需求理解。 */
    public static final String BADCASE_CATEGORY_REQUIREMENT = "requirement";
    /** Bad Case 分类：实现。 */
    public static final String BADCASE_CATEGORY_IMPLEMENTATION = "implementation";
    /** Bad Case 分类：测试缺口。 */
    public static final String BADCASE_CATEGORY_TEST_GAP = "test_gap";
    /** Bad Case 分类：边界。 */
    public static final String BADCASE_CATEGORY_EDGE_CASE = "edge_case";
    /** Bad Case 分类：规范。 */
    public static final String BADCASE_CATEGORY_CONVENTION = "convention";
    /** Bad Case 分类：其它。 */
    public static final String BADCASE_CATEGORY_OTHER = "other";
    /** Bad Case 分类合法值正则。 */
    public static final String BADCASE_CATEGORY_REGEX = BADCASE_CATEGORY_REQUIREMENT + "|" + BADCASE_CATEGORY_IMPLEMENTATION
            + "|" + BADCASE_CATEGORY_TEST_GAP + "|" + BADCASE_CATEGORY_EDGE_CASE
            + "|" + BADCASE_CATEGORY_CONVENTION + "|" + BADCASE_CATEGORY_OTHER;

    /** Bad Case 状态：待处理。 */
    public static final String BADCASE_STATUS_OPEN = "open";
    /** Bad Case 状态：已处理。 */
    public static final String BADCASE_STATUS_PROCESSED = "processed";
    /** Bad Case 状态：已沉淀为检查项（经验库带入）。 */
    public static final String BADCASE_STATUS_CHECKLIST = "checklist";
    /** Bad Case 状态合法值正则。 */
    public static final String BADCASE_STATUS_REGEX = BADCASE_STATUS_OPEN + "|" + BADCASE_STATUS_PROCESSED
            + "|" + BADCASE_STATUS_CHECKLIST;

    /** 记录者身份：人。 */
    public static final String ACTOR_USER = "user";
    /** 记录者身份：agent。 */
    public static final String ACTOR_AGENT = "agent";
    /** 记录者身份合法值正则。 */
    public static final String ACTOR_TYPE_REGEX = ACTOR_USER + "|" + ACTOR_AGENT;

    // ---------------- 任务 / 验收标准 / 活动（阶段 2c） ----------------

    /** 任务类型合法值正则（epic|story|task|bug|subtask，由常量拼接单一来源）。 */
    public static final String TASK_TYPE_REGEX = TYPE_EPIC + "|" + TYPE_STORY + "|" + TYPE_TASK
            + "|" + TYPE_BUG + "|" + TYPE_SUBTASK;

    /** 验收标准/测试案例状态合法值正则（pending|passed|failed）。 */
    public static final String STANDARD_STATUS_REGEX = PENDING + "|" + PASSED + "|" + FAILED;

    /** 活动动作身份类型：系统事件（创建/删除等系统产生的活动）。 */
    public static final String ACTOR_SYSTEM = "system";

    /** 任务优先级：默认（中）。 */
    public static final int PRIORITY_DEFAULT = 3;

    /** 任务列表/上下文默认排序：活动最近 N 条（context.activities 最近 50 条）。 */
    public static final int CONTEXT_ACTIVITY_LIMIT = 50;

    /** 预设状态全局模板 code 集合（11 个阶段态，V28 种子）。 */
    public static final java.util.List<String> DEFAULT_STATE_CODES = java.util.List.of(
            BACKLOG, TODO, DESIGNING, DEVELOPING, REVIEWING, TESTING, DEPLOYING, VERIFYING, BLOCKED, DONE, CLOSED);

    private PmStatus() {
    }
}
