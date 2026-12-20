package com.ruanzh;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 仓库卫生：工具工作区副本（{@code .agents/worktrees/...}，可能嵌套整个仓库）必须被 .gitignore 忽略，
 * 避免被误提交或污染扫描/统计口径；清理命令写在 docs/后端开发规范.md「仓库卫生」。
 */
class RepoHygieneTest {

    @Test
    void gitignoreIgnoresAgentsToolWorktreeCopies() throws IOException {
        Path dir = Paths.get("").toAbsolutePath();
        Path gitignore = null;
        for (int i = 0; i < 6 && dir != null; i++) {
            Path candidate = dir.resolve(".gitignore");
            if (Files.isRegularFile(candidate) && Files.isDirectory(dir.resolve("ruan-commons"))) {
                gitignore = candidate;
                break;
            }
            dir = dir.getParent();
        }
        assertTrue(gitignore != null, "未定位到仓库根 .gitignore");

        List<String> lines = Files.readAllLines(gitignore);
        assertTrue(lines.stream().map(String::trim).anyMatch(".agents/"::equals),
                ".gitignore 必须忽略 .agents/（Orca 等工具 worktree 副本目录）");
    }
}
