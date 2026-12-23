package com.ruanzh.context;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.SaTokenContextException;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;

/**
 * 请求级登录账户上下文。
 *
 * <p>数据权限方言对每条 SQL 都要判断当前登录用户并读取会话里的 {@link LoginAccount}。
 * 若每次查询都直接调 {@code StpUtil}，配合 Sa-Token Redis 存储，一条 SQL 就是 1~2 次
 * Redis 往返：分页 100 行 + N+1 可达数百次。因此在请求入口解析一次登录态并放入本上下文
 * （ThreadLocal），请求内所有 SQL 的方言直接读取这份快照。</p>
 *
 * <p><b>失败关闭约定不变：</b>快照区分「未登录」「已登录但会话无 LoginAccount」两种状态；
 * 后者拿到的 {@code loginAccount} 为 null，方言照旧注入 {@code 1 = 0}，绝不因缓存而放行。</p>
 *
 * <p>无请求上下文（定时任务、{@code @Async} 线程、纯单测）时 {@link #get()} 返回 null，
 * 方言回退到原有的 {@code StpUtil} 实时查询逻辑。本上下文不继承到子线程
 * （未使用 {@code InheritableThreadLocal}），异步线程仍走原逻辑。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class LoginAccountContext {

    private static final ThreadLocal<Snapshot> CURRENT = new ThreadLocal<>();

    private LoginAccountContext() {
    }

    /**
     * 一次请求入口解析得到的登录态快照。
     *
     * <p>{@code apiKey=true} 表示该快照来自 API Key 认证（{@code ApiKeyInterceptor} 加载的
     * {@code LoginAccount} 快照，不建 Sa-Token 会话）：写会话方法（{@code SaTokenUtils.updateLoginAccount/
     * clearPermissionCache}）对这类快照禁止调用；方言/工具类读快照时与 web 快照一视同仁。</p>
     *
     * @param loggedIn     当前请求是否处于登录态
     * @param loginAccount 会话中的登录账户；已登录但会话缺失时为 null（调用方必须失败关闭）
     * @param apiKey       是否 API Key 认证身份（不建 Sa-Token 会话）
     */
    public record Snapshot(boolean loggedIn, LoginAccount loginAccount, boolean apiKey) {

        /** Web 会话快照（apiKey=false）。 */
        public Snapshot(boolean loggedIn, LoginAccount loginAccount) {
            this(loggedIn, loginAccount, false);
        }
    }

    /**
     * 解析当前线程请求的登录态并写入上下文。只应在请求入口调用一次。
     */
    public static void resolveAndBind() {
        CURRENT.set(resolve());
    }

    /**
     * 绑定已解析的登录态快照（请求入口解析结果，或测试直接注入）。生产代码请使用
     * {@link #resolveAndBind()}（web 请求）或 API Key 拦截器路由的快照（{@code apiKey=true}），
     * 仅在需要注入自定义登录态时使用。
     */
    public static void bind(Snapshot snapshot) {
        if (snapshot == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(snapshot);
        }
    }

    /**
     * 解析当前登录态快照（不写入上下文）。
     *
     * <p>异常语义与数据权限方言保持一致：</p>
     * <ul>
     *     <li>{@link NotLoginException}/{@link SaTokenContextException} → 未登录（false）</li>
     *     <li>其它异常（如 Redis 故障）→ 抛出 {@link IllegalStateException}，绝不静默降级为未登录</li>
     * </ul>
     */
    public static Snapshot resolve() {
        boolean loggedIn;
        try {
            loggedIn = StpUtil.isLogin();
        } catch (NotLoginException | SaTokenContextException e) {
            return new Snapshot(false, null);
        } catch (Exception e) {
            throw new IllegalStateException("failed to check login state for data permission", e);
        }
        if (!loggedIn) {
            return new Snapshot(false, null);
        }
        try {
            LoginAccount account = StpUtil.getSession()
                    .getModel(Constants.LOGIN_USER_KEY, LoginAccount.class);
            return new Snapshot(true, account);
        } catch (NotLoginException e) {
            // 已登录却会话缺失：保留 loggedIn=true + account=null，由方言失败关闭
            return new Snapshot(true, null);
        } catch (Exception e) {
            throw new IllegalStateException("failed to load login account for data permission", e);
        }
    }

    /**
     * 读取当前线程的登录态快照；无请求上下文时返回 null（调用方走原逻辑）。
     */
    public static Snapshot get() {
        return CURRENT.get();
    }

    /** 清除当前线程的登录态快照；必须在请求结束时调用，避免线程复用串号。 */
    public static void clear() {
        CURRENT.remove();
    }
}
