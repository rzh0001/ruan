package com.ruanzh.file.contract;

import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.file.entity.SysUserFile;
import com.ruanzh.file.entity.SysUserFileShare;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 文件域逻辑删除统一契约（第二阶段 2.4）：
 * <ul>
 *     <li>{@code sys_user_file} 的软删统一为 {@link BaseEntity#deleted}（逻辑删除列）+ {@code delete_time}，
 *     不再有实体字段 {@code deletedAt}，代码里不再出现 {@code deleted_at}/{@code DELETED_AT} 过滤；</li>
 *     <li>{@code sys_user_file_share} 的撤销语义保留 {@code status=0}（不写 {@code deleted}），
 *     但同样继承 {@link BaseEntity} 的 {@code deleted} 逻辑删除列。</li>
 * </ul>
 *
 * <p>纯单元测试：不需要数据库或 Spring 上下文。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class FileDomainLogicDeleteContractTest {

    /** 文件域主代码根目录（相对模块工作目录：ruan-module-file → 仓库根 → 源码树）。 */
    private static final Path FILE_DOMAIN_MAIN = Path.of("..", "..", "ruan-modules", "ruan-module-file", "src", "main", "java");

    @Test
    void sysUserFile_hasNoDeletedAtField_andUsesBaseEntityDeleted() {
        List<String> fieldNames = Stream.of(SysUserFile.class.getDeclaredFields())
                .map(Field::getName)
                .toList();
        assertFalse(fieldNames.contains("deletedAt"),
                "SysUserFile 不应再有 deletedAt 字段（统一走 BaseEntity.deleted + deleteTime）: " + fieldNames);

        TableInfo tableInfo = TableInfoFactory.ofEntityClass(SysUserFile.class);
        assertEquals("deleted", tableInfo.getLogicDeleteColumn(),
                "sys_user_file 的逻辑删除列应为 deleted，实际=" + tableInfo.getLogicDeleteColumn());
    }

    @Test
    void sysUserFileShare_keepsStatusRevoke_andAlsoUsesDeleted() {
        // B 决策：status=0 撤销语义保留（字段仍在、实体不自己声明 deleted）；deleted 来自 BaseEntity
        List<String> fieldNames = Stream.of(SysUserFileShare.class.getDeclaredFields())
                .map(Field::getName)
                .toList();
        assertTrue(fieldNames.contains("status"), "sys_user_file_share 应保留 status 撤销字段: " + fieldNames);
        assertFalse(fieldNames.contains("deleted"), "deleted 应统一来自 BaseEntity，不在实体自身字段: " + fieldNames);

        TableInfo tableInfo = TableInfoFactory.ofEntityClass(SysUserFileShare.class);
        assertEquals("deleted", tableInfo.getLogicDeleteColumn(),
                "sys_user_file_share 的逻辑删除列应为 deleted，实际=" + tableInfo.getLogicDeleteColumn());
    }

    @Test
    void fileDomainMainCode_hasNoLegacyDeletedAtFilter() throws Exception {
        assertTrue(Files.isDirectory(FILE_DOMAIN_MAIN), "找不到文件域主代码目录: " + FILE_DOMAIN_MAIN.toAbsolutePath());
        try (Stream<Path> files = Files.walk(FILE_DOMAIN_MAIN)) {
            List<Path> hits = files.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> containsLegacyDeletedAt(p))
                    .toList();
            assertTrue(hits.isEmpty(), "文件域主代码不应再引用 deletedAt/deleted_at/DELETED_AT: " + hits);
        }
    }

    private static boolean containsLegacyDeletedAt(Path path) {
        try {
            String source = Files.readString(path);
            return source.contains("deletedAt") || source.contains("DELETED_AT") || source.contains("deleted_at");
        } catch (Exception e) {
            throw new IllegalStateException("读取文件失败: " + path, e);
        }
    }

    @Test
    void baseEntity_deletedIsLogicDeleteColumn() throws Exception {
        Field deleted = BaseEntity.class.getDeclaredField("deleted");
        assertNotNull(deleted.getAnnotation(com.mybatisflex.annotation.Column.class), "BaseEntity.deleted 应标注 @Column");
        assertTrue(deleted.getAnnotation(com.mybatisflex.annotation.Column.class).isLogicDelete(),
                "BaseEntity.deleted 应标注 @Column(isLogicDelete = true)");
    }
}
