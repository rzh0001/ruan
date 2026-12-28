package com.ruanzh.sys.service.biz;

import com.ruanzh.AppProperties;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 出厂超管口令初始化器。
 * <p>
 * V1 迁移里的 admin BCrypt hash 是历史种子（账号 id 与角色绑定不能删除或改写），
 * 运行时口令由 app.bootstrap-admin.password 注入：dev 显式给开发口令，
 * prod 无默认值、必须环境变量提供。仅当账号仍处于「待改密」状态时覆盖，
 * 重启不会把管理员已改好的口令改回去。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
public class BootstrapAdminInitializer implements ApplicationRunner {

    /** 与 V1__init_full.sql 中的种子登录名保持一致 */
    private static final String SEED_ADMIN_LOGIN_NAME = "admin";

    private final AppProperties appProperties;
    private final SysAccountService sysAccountService;
    private final SysAccountBizService sysAccountBizService;
    private final Environment environment;

    @Override
    public void run(ApplicationArguments args) {
        // 启动初始化是系统内部查询：显式标记后才允许绕过匿名 1=0 的失败关闭策略
        SystemContext.runAsInternal(() -> doRun(args));
    }

    private void doRun(ApplicationArguments args) {
        SysAccount admin = sysAccountBizService.findByLoginName(SEED_ADMIN_LOGIN_NAME).orElse(null);
        if (admin == null) {
            log.warn("未找到出厂超管账号 {}，跳过初始口令注入", SEED_ADMIN_LOGIN_NAME);
            return;
        }
        // 已改过口令的账号不覆盖，避免每次重启都把口令重置回配置值
        if (!Boolean.TRUE.equals(admin.getMustChangePassword())) {
            return;
        }

        String initialPassword = appProperties.getBootstrapAdmin().getPassword();
        if (initialPassword == null || initialPassword.isBlank()) {
            if (environment.acceptsProfiles(Profiles.of("prod", "platform"))) {
                throw new IllegalStateException(
                        "prod/platform 环境必须配置 app.bootstrap-admin.password（环境变量 BOOTSTRAP_ADMIN_PASSWORD）");
            }
            log.warn("未配置 app.bootstrap-admin.password，跳过出厂超管初始口令注入");
            return;
        }

        SysAccount update = new SysAccount();
        update.setId(admin.getId());
        // SysAccount 继承的 version 是乐观锁字段，updateById 必须带原值
        update.setVersion(admin.getVersion());
        update.setPassword(PasswordUtil.encryptPassword(initialPassword));
        update.setPwdUpdateTime(LocalDateTime.now());
        update.setMustChangePassword(true);
        sysAccountService.updateById(update);
        log.info("已按配置初始化出厂超管初始口令，首次登录将强制改密");
    }
}
