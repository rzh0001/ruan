package com.ruanzh.message.controller;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.base.BaseController;
import com.ruanzh.ErrorCode;
import com.ruanzh.message.entity.dto.NotificationQueryDto;
import com.ruanzh.message.entity.dto.NotificationVersionDto;
import com.ruanzh.message.entity.vo.NotificationVO;
import com.ruanzh.message.service.NotificationService;
import com.ruanzh.web.domain.Result;
import com.ruanzh.web.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * 通知中心 Web 会话接口（仅本人通知）。
 *
 * <p><b>权限模型</b>：个人自管通知，不新增系统权限码、不使用 {@code @RequirePermission}
 * （带该注解会进入 API Key 白名单）。Web 登录由 SaInterceptor {@code checkLogin()} 保证；
 * API Key 请求因不在 API Key 端点白名单内被 order 85 拒绝 403，且 order 95 对无
 * {@code @RequirePermission} 的 API Key 请求同样 403。所有数据访问在 Service 层强制
 * {@code recipient_id = 当前登录账户ID}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "通知中心接口（Web 会话）")
@RequestMapping("/api/notification")
@RequiredArgsConstructor
public class NotificationController extends BaseController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "我的通知分页")
    @OperationLog(module = "通知中心", action = "查询列表", description = "分页查询当前账户的通知列表", recordParams = false)
    public Result<Page<NotificationVO>> page(@Valid @Parameter(description = "查询条件") NotificationQueryDto queryDto) {
        return success(notificationService.pageMyNotifications(queryDto));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "我的未读通知数")
    @OperationLog(module = "通知中心", action = "未读计数", description = "查询当前账户未读通知数（可按分类）", recordParams = false)
    public Result<Long> unreadCount(@RequestParam(required = false) String category) {
        return success(notificationService.unreadCount(category));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "单条标记已读")
    @OperationLog(module = "通知中心", action = "标记已读", description = "将本人单条通知标记为已读（带乐观锁 version）")
    public Result<Void> markRead(@PathVariable @Parameter(description = "通知ID") UUID id,
                                 @RequestParam(required = false) Long version,
                                 @Valid @RequestBody(required = false) NotificationVersionDto body) {
        notificationService.markRead(id, resolveVersion(version, body));
        return success();
    }

    @PutMapping("/read-all")
    @Operation(summary = "全部标记已读")
    @OperationLog(module = "通知中心", action = "全部已读", description = "将本人全部或指定分类的未读通知标记为已读")
    public Result<Long> readAll(
            @RequestParam(required = false) String category) {
        return success(notificationService.markAllRead(category));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "逻辑删除单条通知")
    @OperationLog(module = "通知中心", action = "删除通知", description = "逻辑删除本人单条通知（带乐观锁 version）")
    public Result<Void> delete(@PathVariable @Parameter(description = "通知ID") UUID id,
                               @RequestParam(required = false) Long version,
                               @Valid @RequestBody(required = false) NotificationVersionDto body) {
        notificationService.deleteMyNotification(id, resolveVersion(version, body));
        return success();
    }

    private Long resolveVersion(Long queryVersion, NotificationVersionDto body) {
        if (queryVersion != null) {
            return queryVersion;
        }
        if (body != null && body.version() != null) {
            return body.version();
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "版本号不能为空");
    }
}
