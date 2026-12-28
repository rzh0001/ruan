# UUID v7 ID 规范

> 本文档描述项目当前的 ID 类型约定。行为规则以根目录 `AGENTS.md` 为准。

## ID 类型约定

| 层 | 类型 | 说明 |
|---|---|---|
| 数据库 | `BINARY(16)` | 所有业务表主键与外键，存储 UUID v7；树形表根节点外键为 `NULL` |
| 后端 Java | `java.util.UUID` | `BaseEntity` 及所有实体的 `id`、外键字段；由 `com.ruanzh.orm.UuidV7Generator` 生成，装配见 `com.ruanzh.orm.UuidV7Config` |
| 转换 | `com.ruanzh.orm.UuidBinaryTypeHandler` | MyBatis-Flex 类型处理器，负责 `BINARY(16) ⇄ UUID` 双向转换 |
| 前端 TS | `string` | 所有实体的 `id`、外键、批量删除 `ids[]`、选中集合均为字符串 |
| 树根哨兵 | `null` / `''` | 前端不再用 `0` 表示顶级/清空；提交给后端时归一为 `null` |

## 后端写法

```java
import com.ruanzh.orm.UuidBinaryTypeHandler;

@Id(keyType = KeyType.Generator, value = "uuidV7")
@Column(typeHandler = UuidBinaryTypeHandler.class)
private UUID id;
```

- 外键字段必须使用 `UUID` + `com.ruanzh.orm.UuidBinaryTypeHandler`，不能用 `Long` 映射 `BINARY(16)`。
- 启动：`java -jar ruan-starter/target/ruan-starter-1.0-exec.jar --spring.profiles.active=dev`

## 前端写法

- 类型定义：`id: string`、外键 `deptId?: string`、批量操作 `ids: string[]`。
- 查询开关用 `id.length > 0`，不用 `id > 0`。
- 树/集合用 `Set<string>`，不用 `Set<number>`。
- 字典码等常量集中在 `src/lib/dictCodes.ts`，业务数据放在各模块 `*.data.ts`。

## 数据库初始化

- Flyway 迁移脚本：`ruan-starter/src/main/resources/db/migration/` 下仅保留 `V1__init_full.sql`（唯一全量终态）与 `V2__bot_init.sql`（5 个 bot 账户种子），是数据库结构的唯一事实来源。
- 数据库初始化或重建从空库执行 Flyway 迁移（baseline-version=0，从 V1 顺序执行至 V2），不另维护全量初始化脚本；旧 V1..V31 历史库与重置版 V1 checksum 不兼容，生产库仅在 owner 明确批准后重建，默认不得触碰。

## 启动故障排查

- 若启动或首次写库报 `The name of "uuidV7" key generator not exist`，说明运行 classpath 中缺少 `com.ruanzh.orm.UuidV7Config`（`uuidV7` 未注册）。这通常是 IDE 增量编译缓存或 Maven 本地旧 jar 与迁移后源码混用所致，而非生成器代码缺陷；先按 `docs/后端开发规范.md`「启动产物版本核对」核对实际运行产物，再用最新 `ruan-starter-1.0-exec.jar` 重打包启动并验证 UUID 主键写入。
