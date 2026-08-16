package com.zfjbkc.structured.util;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 仓库根目录定位工具。
 *
 * <p>配置文件在仓库根的 {@code config/llm-settings.json}；无论从根目录还是模块目录启动，
 * 都需要解析到同一根路径。
 */
public final class ProjectRoots {

    private ProjectRoots() {
    }

    /**
     * 猜测并返回仓库根目录。
     *
     * @return 包含 {@code config/} 或 {@code modules/} 的项目根路径
     */
    public static Path resolve() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (cwd.getFileName() != null && "02-structured-output".equals(cwd.getFileName().toString())) {
            return cwd.getParent().getParent();
        }
        if (Files.exists(cwd.resolve("config/llm-settings.json"))
                || Files.exists(cwd.resolve("config/llm-settings.example.json"))
                || Files.exists(cwd.resolve("modules"))) {
            return cwd;
        }
        Path parent = cwd.getParent();
        if (parent != null && Files.exists(parent.resolve("config/llm-settings.json"))) {
            return parent;
        }
        return cwd;
    }
}
