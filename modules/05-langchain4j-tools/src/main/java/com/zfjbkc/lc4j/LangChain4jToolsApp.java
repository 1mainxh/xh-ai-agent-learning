package com.zfjbkc.lc4j;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Week5 入口：纯库演示 LangChain4j Chat + Tools（对照 Week4 Boot 服务）。
 */
public final class LangChain4jToolsApp {

    private LangChain4jToolsApp() {
    }

    /**
     * @param args 若有参数则整行拼成一条用户问题；否则跑默认两问
     */
    public static void main(String[] args) {
        Path root = resolveProjectRoot();
        Assistant assistant = LangChain4jFactory.createAssistant(root);

        List<String> prompts = new ArrayList<>();
        if (args != null && args.length > 0) {
            prompts.add(String.join(" ", args));
        } else {
            prompts.add("现在上海几点？请调用工具查询。");
            prompts.add("请用工具读取 notes/w04-spring-ai-tools.md 并一句话概括本周目标。");
        }

        for (String prompt : prompts) {
            System.out.println("=== user ===");
            System.out.println(prompt);
            System.out.println("=== assistant ===");
            System.out.println(assistant.chat(prompt));
            System.out.println();
        }
    }

    private static Path resolveProjectRoot() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (cwd.getFileName() != null && "05-langchain4j-tools".equals(cwd.getFileName().toString())) {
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
