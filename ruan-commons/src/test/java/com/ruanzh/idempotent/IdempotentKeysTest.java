package com.ruanzh.idempotent;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link IdempotentKeys} 的确定性 key 生成与参数稳定序列化：
 * 固定长度、字段顺序无关、Map key 顺序无关、超长参数不撑大 key、不可序列化参数 fail-closed。
 */
class IdempotentKeysTest {

    /** 用于测试字段顺序无关的 DTO（record：字段顺序由声明决定）。 */
    record OrderDto(String orderId, String userId, int amount) {
    }

    /** 字段声明顺序与 OrderDto 相反、语义相同的 DTO。 */
    record ReversedOrderDto(int amount, String userId, String orderId) {
    }

    /** 不可序列化对象：空 bean（无 getter、无字段；Jackson 序列化为 "{}" 无意义，且序列化抛异常）。 */
    static class OpaqueBean {
        // 无 getter、无字段
    }

    /** 不可序列化对象：带 getter 但 getter 直接抛异常（稳定序列化必然失败）。 */
    static class ExplodingBean {
        public String getValue() {
            throw new IllegalStateException("getter boom");
        }
    }

    /** 循环引用对象：必然序列化失败。 */
    static class CycleBean {
        private CycleBean self;

        public CycleBean getSelf() {
            return self;
        }

        public void setSelf(CycleBean self) {
            this.self = self;
        }
    }

    @Test
    void build_keyHasFixedLengthAndSafeFormat_forNormalAccount() {
        String accountId = "01900000-0000-7000-8000-000000000001";
        String methodKey = IdempotentKeys.methodSignature(OrderDto.class, "create", new Class<?>[]{OrderDto.class});
        String key = IdempotentKeys.build(accountId, methodKey, new Class<?>[]{OrderDto.class},
                new Object[]{new OrderDto("o1", "u1", 10)});

        // idempotent:{uuid}:{64}:{64}
        assertTrue(key.startsWith("idempotent:" + accountId + ":"), key);
        String[] parts = key.split(":");
        assertEquals(4, parts.length, "key 必须固定四段: " + key);
        assertEquals(IdempotentKeys.HASH_LENGTH, parts[2].length(), "methodHash 固定 64 位");
        assertEquals(IdempotentKeys.HASH_LENGTH, parts[3].length(), "argHash 固定 64 位");
        assertEquals(IdempotentKeys.KEY_PREFIX.length() + accountId.length() + 1 + 64 + 1 + 64, key.length());
    }

    @Test
    void build_usesAnonymousForMissingAccount() {
        String key = IdempotentKeys.build(null, "m", new Class<?>[]{String.class}, new Object[]{"x"});
        assertTrue(key.startsWith("idempotent:anonymous:"), key);
        assertTrue(key.contains(":" + IdempotentKeys.sha256Hex("m") + ":"));
    }

    @Test
    void methodSignature_includesClassMethodAndParamTypes_soOverloadsDiffer() {
        String a = IdempotentKeys.methodSignature(String.class, "create", new Class<?>[]{String.class});
        String b = IdempotentKeys.methodSignature(String.class, "create", new Class<?>[]{Integer.class});
        String c = IdempotentKeys.methodSignature(Integer.class, "create", new Class<?>[]{String.class});
        assertNotEquals(a, b, "重载参数类型不同必须区分");
        assertNotEquals(a, c, "不同类的同名方法必须区分");
        assertTrue(a.contains("java.lang.String#create(java.lang.String)"));
    }

    @Test
    void sameSemanticParams_withDifferentFieldOrderOrWhitespace_produceSameKey() {
        String methodKey = "m";
        Class<?>[] types = {OrderDto.class};
        String key1 = IdempotentKeys.build("acc", methodKey, types, new Object[]{new OrderDto("o1", "u1", 10)});
        String key2 = IdempotentKeys.build("acc", methodKey, types, new Object[]{new OrderDto("o1", "u1", 10)});
        assertEquals(key1, key2);

        // 不同字段声明顺序、相同语义：稳定序列化按字段名排序后摘要一致
        String stableA = IdempotentKeys.stableJson(new Class<?>[]{OrderDto.class},
                new Object[]{new OrderDto("o1", "u1", 10)});
        String stableB = IdempotentKeys.stableJson(new Class<?>[]{ReversedOrderDto.class},
                new Object[]{new ReversedOrderDto(10, "u1", "o1")});
        assertEquals(stableA, stableB, "字段顺序不同但语义相同 → 同一稳定 JSON");
    }

    @Test
    void mapKeyOrder_andWhitespaceDifferences_areNormalized() {
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("b", 2);
        first.put("a", 1);
        Map<String, Object> second = new LinkedHashMap<>();
        second.put("a", 1);
        second.put("b", 2);

        String jsonFirst = IdempotentKeys.stableJson(new Class<?>[]{Map.class}, new Object[]{first});
        String jsonSecond = IdempotentKeys.stableJson(new Class<?>[]{Map.class}, new Object[]{second});
        assertEquals(jsonFirst, jsonSecond, "Map key 顺序不同必须归一");
        assertTrue(jsonFirst.contains("\"a\":1") && jsonFirst.contains("\"b\":2"), jsonFirst);
        // 无缩进/空白噪声
        assertTrue(!jsonFirst.contains("\n") && !jsonFirst.contains(" "), jsonFirst);
    }

    @Test
    void differentParams_produceDifferentKeys() {
        Class<?>[] types = {OrderDto.class};
        String k1 = IdempotentKeys.build("acc", "m", types, new Object[]{new OrderDto("o1", "u1", 10)});
        String k2 = IdempotentKeys.build("acc", "m", types, new Object[]{new OrderDto("o2", "u1", 10)});
        assertNotEquals(k1, k2, "参数不同不得互挡");
    }

    @Test
    void nullArgVsNoArg_differ() {
        String noArg = IdempotentKeys.stableJson(new Class<?>[0], new Object[0]);
        String nullArg = IdempotentKeys.stableJson(new Class<?>[]{String.class}, new Object[]{null});
        assertEquals("[]", noArg);
        assertEquals("[null]", nullArg);
        assertNotEquals(noArg, nullArg, "无参 ≠ 有 null 参数");
    }

    @Test
    void veryLongArg_doesNotGrowKey_andKeyLengthFixed() {
        String huge = "x".repeat(100_000);
        String key = IdempotentKeys.build("acc", "m", new Class<?>[]{String.class}, new Object[]{huge});
        assertEquals(IdempotentKeys.KEY_PREFIX.length() + "acc".length() + 1 + 64 + 1 + 64, key.length(),
                "超长参数只进摘要，key 长度固定");
    }

    @Test
    void loginNameWithSpecialChars_isNeverPartOfKey() {
        // 账户段只接受调用方给的 accountId（UUID 字符串）；恶意 loginName 不参与 key 生成
        String accountId = "01900000-0000-7000-8000-000000000002";
        String key = IdempotentKeys.build(accountId, "m", new Class<?>[]{String.class}, new Object[]{"v"});
        assertTrue(!key.contains("恶意") && !key.contains("\n"), key);
        assertTrue(key.startsWith("idempotent:" + accountId + ":"));
        // 格式：idempotent:{uuid}:{64}:{64}，除 4 个分隔冒号外无多余冒号
        assertEquals(4, key.split(":").length, key);
    }

    @Test
    void weirdAccountId_cannotInjectKeySegments_orBreakFixedLength() {
        // 账户段由调用方（切面）只传 UUID/anonymous；即便传入含冒号/换行/超长的串，
        // 方法摘要与参数摘要两段仍是固定 64 位，key 不会因注入性字符而变长或段数失控。
        String weird = IdempotentKeys.build("bad:name\n注入".repeat(50), "m",
                new Class<?>[]{String.class}, new Object[]{"v"});
        String[] parts = weird.split(":", 3);
        String rest = parts[2];
        String[] hashParts = rest.split(":");
        assertTrue(hashParts.length >= 2);
        assertEquals(IdempotentKeys.HASH_LENGTH, hashParts[hashParts.length - 2].length(),
                "methodHash 仍固定 64 位");
        assertEquals(IdempotentKeys.HASH_LENGTH, hashParts[hashParts.length - 1].length(),
                "argHash 仍固定 64 位");
    }

    @Test
    void unSerializableParam_failsClosedWithSerializationException() {
        // 空 bean：无任何可读属性 → 序列化为 "{}" 无信息量，属于不可稳定序列化，fail-closed
        assertThrows(IdempotentKeys.IdempotentSerializationException.class,
                () -> IdempotentKeys.build("acc", "m", new Class<?>[]{OpaqueBean.class},
                        new Object[]{new OpaqueBean()}),
                "空 bean 必须 fail-closed，不得降级为 identityHashCode 弱摘要");

        // getter 抛异常：序列化必然失败 → fail-closed
        assertThrows(IdempotentKeys.IdempotentSerializationException.class,
                () -> IdempotentKeys.build("acc", "m", new Class<?>[]{ExplodingBean.class},
                        new Object[]{new ExplodingBean()}),
                "getter 抛异常不可序列化 → fail-closed");

        // 循环引用：Jackson 序列化失败 → fail-closed
        CycleBean cycle = new CycleBean();
        cycle.setSelf(cycle);
        assertThrows(IdempotentKeys.IdempotentSerializationException.class,
                () -> IdempotentKeys.build("acc", "m", new Class<?>[]{CycleBean.class}, new Object[]{cycle}),
                "循环引用不可序列化 → fail-closed");
    }

    @Test
    void emptyBean_detectedAsUnSerializable() {
        // 直接验证序列化器对空 bean 的判定：空 bean 必须抛异常（不得静默输出 "{}" 弱摘要）
        assertThrows(IdempotentKeys.IdempotentSerializationException.class,
                () -> IdempotentKeys.stableJson(new Class<?>[]{OpaqueBean.class}, new Object[]{new OpaqueBean()}));
    }

    @Test
    void emptyMap_isAllowed_asDeterministicValue_notTreatedAsEmptyBean() {
        // 空 Map（Map.of() 等）是合法确定值 {}，必须允许（不得 503）
        String json = IdempotentKeys.stableJson(new Class<?>[]{Map.class}, new Object[]{Map.of()});
        assertEquals("[{}]", json, "空 Map 应稳定序列化为 {}");
        // 空 Map 与「空 bean」必须区分：空 bean 仍 fail-closed
        assertThrows(IdempotentKeys.IdempotentSerializationException.class,
                () -> IdempotentKeys.stableJson(new Class<?>[]{OpaqueBean.class}, new Object[]{new OpaqueBean()}));
    }

    @Test
    void emptyMapParams_produceSameKey_andDifferentMapsDiffer() {
        Class<?>[] types = {Map.class};
        String k1 = IdempotentKeys.build("acc", "m", types, new Object[]{Map.of()});
        String k2 = IdempotentKeys.build("acc", "m", types, new Object[]{Map.of()});
        assertEquals(k1, k2, "空 Map 参数同值同 key");
        String nonEmpty = IdempotentKeys.build("acc", "m", types,
                new Object[]{Map.of("a", 1)});
        assertNotEquals(k1, nonEmpty, "空 Map 与非空 Map 不得同 key");
    }

    @Test
    void collectionAndBasicTypes_serializeStably() {
        List<String> a = new ArrayList<>(List.of("x", "y"));
        List<String> b = new ArrayList<>(List.of("x", "y"));
        assertEquals(IdempotentKeys.stableJson(new Class<?>[]{List.class}, new Object[]{a}),
                IdempotentKeys.stableJson(new Class<?>[]{List.class}, new Object[]{b}));
        String json = IdempotentKeys.stableJson(
                new Class<?>[]{String.class, Integer.class, Boolean.class},
                new Object[]{"中文", 42, true});
        assertEquals("[\"中文\",42,true]", json);
    }
}
