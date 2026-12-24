package com.ruanzh.idempotent;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link IdempotentAspect} 的真实 AOP 代理行为（{@code AspectJProxyFactory} 走 Spring AOP，
 * 非 mock 自证）：
 * <ul>
 *     <li>Redis 三态 {@code setIfAbsentOrThrow} 与 {@code deleteOrThrow} 由 {@link RedisUtil} 桩驱动
 *         （内存键存在性 + TTL 记录），观察切面是否真的调用 SETNX / DELETE 以及调用参数；</li>
 *     <li>业务方法真实执行（调用计数 + 返回值 + 异常），验证 SETNX 成功才执行、重复拒绝不执行、
 *         失败删 key 后重试成功、成功不删 key、不同参数/不同账户不互挡；</li>
 *     <li>无登录账户（anonymous + 参数摘要）与 API Key 快照（LoginAccountContext.Snapshot）身份读取；</li>
 *     <li>Servlet 对象参数跳过；不可序列化参数 fail-closed；TTL 默认 10 秒与覆盖值；注解元数据。</li>
 * </ul>
 */
class IdempotentAspectTest {

    /** 测试业务目标：真实业务方法（调用计数 + 可配置成功/失败）。 */
    static class DemoService {
        int executions;
        boolean fail;

        @Idempotent
        public String create(String orderId) {
            executions++;
            if (fail) {
                throw new IllegalStateException("业务失败");
            }
            return "ok:" + orderId;
        }

        @Idempotent(ttlSeconds = 30, message = "请勿重复提交订单")
        public String customTtl(String orderId) {
            executions++;
            return "ok:" + orderId;
        }

        @Idempotent
        public String withRequest(HttpServletRequest request, String orderId) {
            executions++;
            return "ok:" + orderId;
        }

        @Idempotent
        public String withOpaque(Opaque opaque) {
            executions++;
            return "ok";
        }

        @Idempotent
        public String noArg() {
            executions++;
            return "ok";
        }

        @Idempotent
        public String throwBusiness(String orderId) {
            executions++;
            throw new BusinessException(400, "业务校验失败");
        }

        @Idempotent
        public String withMap(Map<String, Object> payload) {
            executions++;
            return "map:" + payload.size();
        }

        @Idempotent(ttlSeconds = 0)
        public String zeroTtl(String orderId) {
            executions++;
            return "ok:" + orderId;
        }
    }

    /** 不可序列化参数对象（无 getter/无字段，Jackson 无法稳定序列化）。 */
    static class Opaque {
    }

    /** 接口式 Service（项目里 Service 多为 interface + impl），验证 JDK 代理下 @Idempotent 仍生效。 */
    interface OrderService {
        String place(String orderId);
    }

    static class OrderServiceImpl implements OrderService {
        int executions;

        @Override
        @Idempotent
        public String place(String orderId) {
            executions++;
            return "placed:" + orderId;
        }
    }

    /** 内存 Redis 桩：记录 SETNX 写入的 key/TTL 与 DELETE 调用，语义与真实 SETNX 一致。 */
    private final Map<String, Long> keys = new java.util.concurrent.ConcurrentHashMap<>();
    private RedisUtil redisUtil;
    private DemoService target;
    private DemoService proxy;
    private String lastSetKey;
    private Long lastSetTtl;
    private int setIfAbsentCalls;
    private int deleteCalls;
    private boolean failSetIfAbsent;
    private boolean failDelete;

    @BeforeEach
    void setUp() {
        redisUtil = mock(RedisUtil.class);
        when(redisUtil.setIfAbsentOrThrow(anyString(), anyString(), anyLong())).thenAnswer(inv -> {
            synchronized (keys) {
                setIfAbsentCalls++;
                String key = inv.getArgument(0);
                long ttl = inv.getArgument(2);
                lastSetKey = key;
                lastSetTtl = ttl;
                if (failSetIfAbsent) {
                    throw new RedisUtil.RedisAccessException("redis down");
                }
                // SETNX 原子语义：putIfAbsent 返回 null 表示写入成功，非 null 表示 key 已存在
                return keys.putIfAbsent(key, ttl) == null;
            }
        });
        when(redisUtil.deleteOrThrow(anyString())).thenAnswer(inv -> {
            deleteCalls++;
            if (failDelete) {
                throw new RedisUtil.RedisAccessException("redis delete down");
            }
            return keys.remove(inv.getArgument(0)) != null;
        });

        target = new DemoService();
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new IdempotentAspect(redisUtil));
        proxy = factory.getProxy();
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    @Test
    void firstCall_executesBusinessMethod_andSecondCallWithinTtl_isRejected() {
        assertEquals("ok:o1", proxy.create("o1"));
        assertEquals(1, target.executions, "SETNX 成功必须执行业务方法");
        assertEquals(1, keys.size(), "key 必须写入 Redis");
        assertEquals(10L, lastSetTtl, "默认 TTL 10 秒");

        BusinessException ex = assertThrows(BusinessException.class, () -> proxy.create("o1"));
        assertEquals(4009, ex.getCode(), "重复请求错误码 REPEAT_REQUEST");
        assertEquals("重复请求，请勿重复提交", ex.getMessage());
        assertEquals(1, target.executions, "重复请求不得执行业务方法");
    }

    @Test
    void businessException_deletesKey_andRetrySucceeds() {
        target.fail = true;
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> proxy.create("o2"));
        assertEquals("业务失败", ex.getMessage(), "业务异常必须原样传播");
        assertEquals(1, target.executions);
        assertEquals(1, deleteCalls, "业务抛异常必须调用 delete 删 key");
        assertTrue(keys.isEmpty(), "key 必须被删除，允许客户端重试");

        target.fail = false;
        assertEquals("ok:o2", proxy.create("o2"), "删 key 后重试必须成功");
        assertEquals(2, target.executions);
        assertEquals(1, deleteCalls, "成功路径不得再删 key");
    }

    @Test
    void businessException_businessExceptionType_alsoDeletesKey() {
        // 业务抛 BusinessException（不是 RuntimeException 兜底分支）同样删 key
        BusinessException ex = assertThrows(BusinessException.class, () -> proxy.throwBusiness("o-biz"));
        assertEquals(400, ex.getCode());
        assertEquals("业务校验失败", ex.getMessage());
        assertEquals(1, deleteCalls, "BusinessException 也必须删 key");
        assertTrue(keys.isEmpty());
    }

    @Test
    void businessSuccess_doesNotDeleteKey_keyKeptUntilTtl() {
        proxy.create("o3");
        assertEquals(0, deleteCalls, "业务成功不得主动删除 key");
        assertTrue(keys.containsKey(lastSetKey), "key 保留到 TTL 过期");
        assertEquals(10L, keys.get(lastSetKey));
    }

    @Test
    void differentParams_doNotBlockEachOther() {
        assertEquals("ok:o4", proxy.create("o4"));
        assertEquals("ok:o5", proxy.create("o5"));
        assertEquals(2, target.executions, "不同参数都能执行");
        assertEquals(2, keys.size());
    }

    @Test
    void differentAccounts_doNotBlockEachOther() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true,
                account("01900000-0000-7000-8000-000000000011"), false));
        assertEquals("ok:o6", proxy.create("o6"));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true,
                account("01900000-0000-7000-8000-000000000022"), false));
        assertEquals("ok:o6", proxy.create("o6"), "不同账户同方法同参数都能执行");
        assertEquals(2, target.executions);
        assertTrue(lastSetKey.startsWith("idempotent:01900000-0000-7000-8000-000000000022:"),
                "key 必须使用账户 UUID: " + lastSetKey);
    }

    @Test
    void apiKeySnapshot_accountIdIsUsed_andWebSameAccountBlocksApiKey() {
        LoginAccount account = account("01900000-0000-7000-8000-000000000033");
        // API Key 认证快照（apiKey=true）命中：取 accountId
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
        assertEquals("ok:o7", proxy.create("o7"));
        assertTrue(lastSetKey.contains(":01900000-0000-7000-8000-000000000033:"),
                "API Key 快照的 accountId 必须进入 key: " + lastSetKey);

        // 同一账户 web 快照（apiKey=false）同参数：互挡（统一一套防重的预期行为）
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, false));
        BusinessException ex = assertThrows(BusinessException.class, () -> proxy.create("o7"));
        assertEquals(4009, ex.getCode());
        assertEquals(1, target.executions, "同账户 web 与 API Key 同参数互挡，不重复执行");
    }

    @Test
    void anonymousAccount_blocksSameParams_butAllowsDifferentParams() {
        // 无登录账户：anonymous + 参数摘要（不静默放行）
        assertEquals("ok:o8", proxy.create("o8"));
        assertTrue(lastSetKey.startsWith("idempotent:anonymous:"), lastSetKey);
        BusinessException ex = assertThrows(BusinessException.class, () -> proxy.create("o8"));
        assertEquals(4009, ex.getCode());
        assertEquals(1, target.executions, "匿名同参数重复拒绝");

        assertEquals("ok:o9", proxy.create("o9"), "匿名不同参数不挡");
        assertEquals(2, target.executions);
    }

    @Test
    void loggedInSnapshotWithoutAccountId_fallsBackToAnonymous_notBypass() {
        // 已登录但无 accountId（异常快照）：归为 anonymous 仍参与防重，不静默放行
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, new LoginAccount(), false));
        assertEquals("ok:o-anon", proxy.create("o-anon"));
        assertTrue(lastSetKey.startsWith("idempotent:anonymous:"), lastSetKey);
        assertThrows(BusinessException.class, () -> proxy.create("o-anon"));
    }

    @Test
    void redisSetIfAbsentFailure_failsClosed_businessNotExecuted() {
        failSetIfAbsent = true;
        BusinessException ex = assertThrows(BusinessException.class, () -> proxy.create("o10"));
        assertEquals(503, ex.getCode(), "Redis 故障 → 503 fail-closed");
        assertEquals("防重复提交服务不可用", ex.getMessage());
        assertEquals(0, target.executions, "Redis 故障不得执行业务方法");
        assertEquals(0, deleteCalls);
    }

    @Test
    void servletParameter_isSkipped_andBusinessStillProtected() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        assertEquals("ok:o11", proxy.withRequest(request, "o11"));
        assertEquals(1, target.executions);
        // Servlet 参数不参与摘要：换一个 request 实例（同参数）仍被拒
        HttpServletRequest another = mock(HttpServletRequest.class);
        assertThrows(BusinessException.class, () -> proxy.withRequest(another, "o11"));
        assertEquals(1, target.executions);
    }

    @Test
    void unSerializableParam_failsClosed_businessNotExecuted() {
        BusinessException ex = assertThrows(BusinessException.class, () -> proxy.withOpaque(new Opaque()));
        assertEquals(503, ex.getCode(), "不可序列化参数 fail-closed");
        assertEquals(0, target.executions);
        assertEquals(0, setIfAbsentCalls, "序列化失败不得触碰 Redis");
    }

    @Test
    void ttlAndMessageOverride_areHonored() {
        assertEquals("ok:o12", proxy.customTtl("o12"));
        assertEquals(30L, lastSetTtl, "注解 ttlSeconds 覆盖默认 10 秒");
        BusinessException ex = assertThrows(BusinessException.class, () -> proxy.customTtl("o12"));
        assertEquals("请勿重复提交订单", ex.getMessage(), "注解 message 覆盖默认消息");
        assertEquals(4009, ex.getCode());
    }

    @Test
    void nonPositiveTtl_fallsBackToDefault10_andStillProtects() {
        // 阮老师第 1 条：非正数 ttlSeconds 告警并回落默认 10 秒（仍有防重保护，不静默放行）
        assertEquals("ok:o14", proxy.zeroTtl("o14"));
        assertEquals(10L, lastSetTtl, "ttlSeconds<=0 回落默认 10 秒");
        BusinessException ex = assertThrows(BusinessException.class, () -> proxy.zeroTtl("o14"));
        assertEquals(4009, ex.getCode(), "回落后仍具备防重保护");
        assertEquals(1, target.executions);
    }

    @Test
    void emptyMapParam_isAllowed_andRepeatsAreRejected() {
        // 阮老师第 3 条：空 Map（Map.of()）是合法确定值，不得 503；同参数第二次仍被拒 4009
        assertEquals("map:0", proxy.withMap(java.util.Map.of()));
        assertEquals(1, target.executions, "空 Map 参数应正常执行（不得 fail-closed）");
        BusinessException ex = assertThrows(BusinessException.class, () -> proxy.withMap(java.util.Map.of()));
        assertEquals(4009, ex.getCode(), "空 Map 同参数第二次必须 4009");
        assertEquals(1, target.executions, "重复请求不得执行业务方法");
    }

    @Test
    void noArgMethod_usesEmptyParamsStable() {
        assertEquals("ok", proxy.noArg());
        assertThrows(BusinessException.class, () -> proxy.noArg());
        assertEquals(1, target.executions);
    }

    @Test
    void deleteFailure_doesNotSwallowOriginalBusinessException() {
        failDelete = true;
        target.fail = true;
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> proxy.create("o13"));
        assertEquals("业务失败", ex.getMessage(), "删 key 失败不得吞掉原异常");
        assertEquals(1, deleteCalls, "删 key 被调用且失败");
    }

    @Test
    void concurrentSameParams_onlyOneExecutesBusinessMethod() throws Exception {
        // 并发同参数：SETNX 原子性保证只有一个线程执行业务方法，其余被拒（业务方法计数 == 1）
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(4);
        java.util.concurrent.atomic.AtomicInteger ok = new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger rejected = new java.util.concurrent.atomic.AtomicInteger();
        for (int i = 0; i < 4; i++) {
            new Thread(() -> {
                try {
                    start.await();
                    proxy.create("concurrent");
                    ok.incrementAndGet();
                } catch (BusinessException e) {
                    if (e.getCode() == 4009) {
                        rejected.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            }).start();
        }
        start.countDown();
        assertTrue(done.await(5, java.util.concurrent.TimeUnit.SECONDS), "并发请求应在 5 秒内完成");
        assertEquals(1, ok.get(), "并发同参数只允许一个成功");
        assertEquals(3, rejected.get(), "其余并发请求必须被拒（REPEAT_REQUEST）");
        assertEquals(1, target.executions, "业务方法只执行一次");
    }

    @Test
    void interfaceBasedService_jdkProxy_stillAppliesIdempotent() {
        // 项目 Service 多为 interface + impl：JDK 代理下切面必须仍能拦截并读到实现方法上的 @Idempotent
        OrderServiceImpl impl = new OrderServiceImpl();
        // AspectJProxyFactory 对接口目标默认生成 JDK 代理，并应用 @Aspect 切面
        AspectJProxyFactory pf = new AspectJProxyFactory(impl);
        pf.setInterfaces(OrderService.class);
        pf.addAspect(new IdempotentAspect(redisUtil));
        OrderService serviceProxy = (OrderService) pf.getProxy();

        assertEquals("placed:iface", serviceProxy.place("iface"));
        assertEquals(1, impl.executions, "JDK 代理下业务方法必须执行一次");
        BusinessException ex = assertThrows(BusinessException.class, () -> serviceProxy.place("iface"));
        assertEquals(4009, ex.getCode(), "JDK 代理下同参数重复请求仍被拒");
        assertEquals(1, impl.executions, "重复请求不得执行业务方法");
    }

    @Test
    void annotationMetadata_defaultsAndRetention() throws NoSuchMethodException {
        Method create = DemoService.class.getMethod("create", String.class);
        Idempotent annotation = create.getAnnotation(Idempotent.class);
        assertNotNull(annotation, "注解必须 RUNTIME 可见");
        assertEquals(10, annotation.ttlSeconds(), "默认 TTL 10 秒");
        assertEquals("重复请求，请勿重复提交", annotation.message(), "默认消息");

        Method custom = DemoService.class.getMethod("customTtl", String.class);
        Idempotent customAnnotation = custom.getAnnotation(Idempotent.class);
        assertEquals(30, customAnnotation.ttlSeconds());
        assertEquals("请勿重复提交订单", customAnnotation.message());
    }

    @Test
    void aspectOrder_isOutsideDefaultTransactionOrder() {
        assertTrue(IdempotentAspect.ORDER < Ordered.LOWEST_PRECEDENCE,
                "切面必须在 @Transactional 默认 LOWEST_PRECEDENCE 外层");
        assertEquals(IdempotentAspect.ORDER,
                IdempotentAspect.class.getAnnotation(Order.class).value(), "@Order 与常量一致");
        assertFalse(IdempotentAspect.class.getAnnotation(Order.class).value() == Ordered.HIGHEST_PRECEDENCE,
                "不能抢占最高优先级（要晚于安全拦截器）");
    }

    private static LoginAccount account(String id) {
        LoginAccount account = new LoginAccount();
        account.setId(UUID.fromString(id));
        account.setLoginName("user");
        return account;
    }
}
