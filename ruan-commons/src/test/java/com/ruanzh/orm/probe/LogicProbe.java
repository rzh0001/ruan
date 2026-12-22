package com.ruanzh.orm.probe;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.base.UuidBinaryTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.UUID;

/**
 * 逻辑删除 SQL 探针实体（测试专用）：继承 {@link BaseEntity}，
 * 仅用于让 MyBatis-Flex 扫描出带 {@code isLogicDelete} 的
 * {@link com.mybatisflex.core.table.TableInfo}（ruan-commons 测试类路径无业务模块实体可引用）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table("t_logic_probe")
public class LogicProbe extends BaseEntity {

    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    private String name;

    private UUID deptId;
}
