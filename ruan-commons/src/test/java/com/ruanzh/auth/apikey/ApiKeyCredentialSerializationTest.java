package com.ruanzh.auth.apikey;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ApiKeyAuthenticator.ApiKeyCredential} 的 JDK 序列化契约（重要-1）：
 * {@code ApiKeyAuthenticatorImpl} 用 {@code RedisUtil} 的默认 {@code JdkSerializationRedisSerializer}
 * 把凭据元数据写入 {@code apikey:meta:v2:{sha256(key)}} 缓存，record 不实现 {@link Serializable}
 * 会抛 {@code NotSerializableException} 导致缓存永远不命中。本测试确认：
 * <ul>
 *     <li>record 实现 {@link Serializable} 且有显式 {@code serialVersionUID}（类内声明的 long 字段）；</li>
 *     <li>JDK 序列化 + 反序列化后全部字段值相等（含 {@code allowedPermissionCodes} 不可变集合、{@code LocalDateTime}、{@code expiresAt=null}）；</li>
 *     <li>反序列化后两条 record 的 {@code equals} 成立（record 的 equals 基于全部组件）。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
class ApiKeyCredentialSerializationTest {

    private static ApiKeyAuthenticator.ApiKeyCredential sample(LocalDateTime expiresAt) {
        return new ApiKeyAuthenticator.ApiKeyCredential(
                UUID.fromString("018f7c3e-0000-7000-8000-000000000001"),
                "pk_8f3a1b2c9d0e1f2a",
                UUID.fromString("018f7c3e-0000-7000-8000-000000000002"),
                ApiKeySigner.secretHash("sk_0123456789abcdef0123456789abcdef"),
                Set.of("file:upload", "orders:read"),
                false,
                false,
                expiresAt,
                1);
    }

    private static byte[] jdkSerialize(Object value) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(value);
        }
        return bos.toByteArray();
    }

    private static Object jdkDeserialize(byte[] bytes) throws Exception {
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            return ois.readObject();
        }
    }

    @Test
    void credential_implementsSerializable_withExplicitSerialVersionUID() {
        assertTrue(Serializable.class.isAssignableFrom(ApiKeyAuthenticator.ApiKeyCredential.class),
                "ApiKeyCredential 必须实现 Serializable（RedisUtil 默认 JDK 序列化写 apikey:meta 缓存）");
        long uid = java.io.ObjectStreamClass.lookup(ApiKeyAuthenticator.ApiKeyCredential.class).getSerialVersionUID();
        assertNotEquals(0L, uid, "必须显式声明 serialVersionUID（避免类结构变化后旧缓存反序列化 InvalidClassException）");
        assertEquals(2L, uid, "serialVersionUID 固定为 2L（与 v2 缓存键前缀共同使旧缓存失配）");
    }

    @Test
    void credential_jdkRoundTrip_withExpiresAt_preservesAllFields() throws Exception {
        LocalDateTime expiresAt = LocalDateTime.of(2027, 1, 2, 3, 4, 5, 123_456_789);
        ApiKeyAuthenticator.ApiKeyCredential original = sample(expiresAt);

        Object restored = jdkDeserialize(jdkSerialize(original));

        ApiKeyAuthenticator.ApiKeyCredential credential =
                assertInstanceOf(ApiKeyAuthenticator.ApiKeyCredential.class, restored);
        assertEquals(original, credential, "反序列化后 record equals 成立（全部字段值一致）");
        assertEquals(original.apiKeyId(), credential.apiKeyId());
        assertEquals(original.apiKeyPublic(), credential.apiKeyPublic());
        assertEquals(original.accountId(), credential.accountId());
        assertEquals(original.secretHash(), credential.secretHash());
        assertEquals(original.allowedPermissionCodes(), credential.allowedPermissionCodes());
        assertEquals(original.revoked(), credential.revoked());
        assertEquals(original.deleted(), credential.deleted());
        assertEquals(expiresAt, credential.expiresAt());
        assertEquals(original.accountStatus(), credential.accountStatus());
        assertTrue(credential.allowedPermissionCodes().contains("file:upload"));
        assertTrue(credential.allowedPermissionCodes().contains("orders:read"));
    }

    @Test
    void credential_jdkRoundTrip_withNullExpiresAt_preservesAllFields() throws Exception {
        ApiKeyAuthenticator.ApiKeyCredential original = sample(null);

        Object restored = jdkDeserialize(jdkSerialize(original));

        ApiKeyAuthenticator.ApiKeyCredential credential =
                assertInstanceOf(ApiKeyAuthenticator.ApiKeyCredential.class, restored);
        assertEquals(original, credential);
        assertNull(credential.expiresAt(), "expiresAt=null 表示永不过期，往返后仍为 null");
    }

    @Test
    void credential_compactConstructor_normalizesNullScopesToEmptySet_serializable() throws Exception {
        ApiKeyAuthenticator.ApiKeyCredential original = new ApiKeyAuthenticator.ApiKeyCredential(
                UUID.randomUUID(), "pk_x", UUID.randomUUID(), "hash", null, true, false, null, 0);

        ApiKeyAuthenticator.ApiKeyCredential credential =
                assertInstanceOf(ApiKeyAuthenticator.ApiKeyCredential.class, jdkDeserialize(jdkSerialize(original)));
        assertEquals(Set.of(), credential.allowedPermissionCodes(), "null allowedPermissionCodes 规范化为空集（fail-closed），往返后仍可比较");
        assertEquals(original, credential);
    }
}
