package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.ruanzh.sys.entity.table.SysAccountTableDef.SYS_ACCOUNT;

/**
 * 生产环境测试 bot 种子防呆。
 *
 * <p>{@code V2__bot_init.sql} 仅用于本地/测试新建库；若未来生产新库误加载 V2，
 * 生产 profile 启动时立即 fail-fast，避免带测试 bot 账号对外提供服务。
 * 真正上生产前需按独立切换方案处理 Flyway 历史与 V2 脚本（本任务不涉及）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@Profile("prod")
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
@RequiredArgsConstructor
public class ProdBotSeedGuard implements ApplicationRunner {

    private static final List<String> TEST_BOT_LOGIN_NAMES = List.of(
            "bot_zongzhi", "bot_laoba", "bot_reviewer", "bot_tester", "bot_deploy");

    private final SysAccountMapper sysAccountMapper;

    @Override
    public void run(ApplicationArguments args) {
        long count = SystemContext.callAsInternal(() -> sysAccountMapper.selectCountByQuery(
                QueryWrapper.create()
                        .where(SYS_ACCOUNT.LOGIN_NAME.in(TEST_BOT_LOGIN_NAMES))));
        if (count > 0) {
            throw new IllegalStateException(
                    "生产库检测到测试 bot 种子账号（V2__bot_init.sql 不得在生产执行），已拒绝启动");
        }
        log.debug("生产环境未检测到测试 bot 种子账号");
    }
}
