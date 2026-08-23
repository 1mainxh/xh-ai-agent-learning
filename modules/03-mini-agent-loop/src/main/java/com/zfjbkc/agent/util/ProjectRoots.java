package com.zfjbkc.agent.util;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 定位仓库根目录，以便加载 {@code config/llm-settings.json} 与 {@code doc/}。
 */
public final class ProjectRoots {

    private ProjectRoots() {
    }

    /**
     * @return 仓库根路径
     */
    public static Path resolve() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (cwd.getFileName() != null && "03-mini-agent-loop".equals(cwd.getFileName().toString())) {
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
