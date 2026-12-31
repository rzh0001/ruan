package com.ruanzh.pm.service.biz;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmTaskActivityService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.lang.reflect.RecordComponent;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PmTaskActivityLog} 单测：活动只追加（INSERT）、actor 取当前登录账户、actorType 按认证方式推导
 * （web→user / API Key→agent / 系统事件→system）、edit metadata 为 [{field,from,to}] 数组、
 * attachment metadata 为 {ownerType,ownerId,fileName}、VO 不暴露 deleted/deleteTime。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmTaskActivityLogTest {

    @Mock
    private PmTaskActivityService pmTaskActivityService;
    @Mock
    private ProjectPermissionService projectPermissionService;

    private PmTaskActivityLog log;

    private final UUID accountId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        log = new PmTaskActivityLog(pmTaskActivityService, projectPermissionService);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(accountId);
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    @Test
    void append_setsActorAndActorTypeUser_andSavesOnlyInsert() {
        PmTaskActivity saved = log.append(taskId, projectId, PmStatus.OP_COMMENT, "评论", null, "sess", "model");

        ArgumentCaptor<PmTaskActivity> captor = ArgumentCaptor.forClass(PmTaskActivity.class);
        verify(pmTaskActivityService).save(captor.capture());
        PmTaskActivity entity = captor.getValue();
        assertEquals(taskId, entity.getTaskId());
        assertEquals(projectId, entity.getProjectId());
        assertEquals(PmStatus.OP_COMMENT, entity.getOperation());
        assertEquals(accountId, entity.getActorId());
        assertEquals(PmStatus.ACTOR_USER, entity.getActorType(), "web 会话 actorType=user");
        assertEquals("评论", entity.getBody());
        assertEquals("sess", entity.getSessionId());
        assertEquals("model", entity.getModel());
        assertNotNull(saved);
    }

    @Test
    void apiKeySnapshot_actorTypeAgent_andAppendSystemActorTypeSystem() {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
        log.append(taskId, projectId, PmStatus.OP_COMMENT, "ai", null, null, null);
        PmTaskActivity systemActivity = log.appendSystem(taskId, projectId, "创建任务", null);

        ArgumentCaptor<PmTaskActivity> captor = ArgumentCaptor.forClass(PmTaskActivity.class);
        verify(pmTaskActivityService, org.mockito.Mockito.times(2)).save(captor.capture());
        assertEquals(PmStatus.ACTOR_AGENT, captor.getAllValues().get(0).getActorType(), "API Key → agent");
        assertEquals(PmStatus.OP_SYSTEM, captor.getAllValues().get(1).getOperation());
        assertEquals(PmStatus.ACTOR_SYSTEM, captor.getAllValues().get(1).getActorType());
        assertNotNull(systemActivity);
    }

    @Test
    void editMetadata_isJsonArrayOfFieldFromTo() {
        String json = PmTaskActivityLog.editMetadata(List.of(
                new PmTaskActivityLog.FieldChange("status", "backlog", "done"),
                new PmTaskActivityLog.FieldChange("assigneeId", null, "u-1")));

        assertTrue(json.startsWith("[") && json.contains("\"field\":\"status\"")
                && json.contains("\"from\":\"backlog\"") && json.contains("\"to\":\"done\""), json);
        assertTrue(json.contains("\"field\":\"assigneeId\"") && json.contains("\"from\":null"), json);
        assertFalse(json.contains("delete"), json);
    }

    @Test
    void attachmentMetadata_isJsonObjectWithOwnerTypeOwnerIdFileName() {
        String json = PmTaskActivityLog.attachmentMetadata(PmStatus.OWNER_STANDARD, taskId, "shot.png");
        assertTrue(json.contains("\"ownerType\":\"standard\"") && json.contains("\"ownerId\":\"" + taskId + "\"")
                && json.contains("\"fileName\":\"shot.png\""), json);
    }

    @Test
    void toVo_mapsFields_andNeverExposesDeleted() {
        PmTaskActivity a = new PmTaskActivity();
        a.setId(UUID.randomUUID());
        a.setProjectId(projectId);
        a.setTaskId(taskId);
        a.setOperation(PmStatus.OP_EDIT);
        a.setActorId(accountId);
        a.setActorType(PmStatus.ACTOR_USER);
        a.setMetadata("[{\"field\":\"status\"}]");
        a.setSessionId("s");
        a.setModel("m");
        a.setVersion(0L);
        var vo = PmTaskActivityLog.toVo(a, "老八");
        assertEquals(a.getId(), vo.id());
        assertEquals(PmStatus.OP_EDIT, vo.operation());
        assertEquals("[{\"field\":\"status\"}]", vo.metadata());
        for (RecordComponent c : vo.getClass().getRecordComponents()) {
            assertFalse("deleted".equals(c.getName()) || "deleteTime".equals(c.getName()),
                    "VO 不得暴露 deleted/deleteTime");
        }
        assertNull(PmTaskActivityLog.toVo(null, null));
    }
}
