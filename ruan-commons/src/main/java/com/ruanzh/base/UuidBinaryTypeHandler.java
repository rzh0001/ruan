package com.ruanzh.base;
import java.util.UUID;

import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.TypeHandler;

import java.nio.ByteBuffer;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * {@link UUID} 与 MySQL {@code BINARY(16)} 的双向转换处理器。
 * <p>
 * 字节序与 MySQL {@code UUID_TO_BIN(uuid)} 保持一致（高 8 字节 = mostSigBits，
 * 低 8 字节 = leastSigBits），因此应用生成的 UUID 与 SQL 脚本中
 * {@code UUID_TO_BIN('...')} 写入的字节完全兼容。
 */
public class UuidBinaryTypeHandler implements TypeHandler<UUID> {

    @Override
    public void setParameter(PreparedStatement ps, int i, UUID uuid, JdbcType jdbcType) throws SQLException {
        if (uuid == null) {
            ps.setBytes(i, null);
        } else {
            ps.setBytes(i, toBytes(uuid));
        }
    }

    @Override
    public UUID getResult(ResultSet rs, String columnName) throws SQLException {
        byte[] b = rs.getBytes(columnName);
        return b == null ? null : fromBytes(b);
    }

    @Override
    public UUID getResult(ResultSet rs, int columnIndex) throws SQLException {
        byte[] b = rs.getBytes(columnIndex);
        return b == null ? null : fromBytes(b);
    }

    @Override
    public UUID getResult(CallableStatement cs, int columnIndex) throws SQLException {
        byte[] b = cs.getBytes(columnIndex);
        return b == null ? null : fromBytes(b);
    }

    private static byte[] toBytes(UUID uuid) {
        ByteBuffer bb = ByteBuffer.allocate(16);
        bb.putLong(uuid.getMostSignificantBits());
        bb.putLong(uuid.getLeastSignificantBits());
        return bb.array();
    }

    private static UUID fromBytes(byte[] b) {
        if (b == null || b.length < 16) {
            return null;
        }
        ByteBuffer bb = ByteBuffer.wrap(b);
        return new UUID(bb.getLong(), bb.getLong());
    }
}
