package com.zfjbkc.session.memory;

import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.Message;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 基于 JSON 文件的 {@link ChatMemoryRepository} 实现，每个 conversationId 对应一个文件。
 */
public class FileJsonChatMemoryRepository implements ChatMemoryRepository {

    private static final Pattern SAFE_ID = Pattern.compile("[a-zA-Z0-9._-]+");
    private static final String JSON_SUFFIX = ".json";
    private static final String TMP_SUFFIX = ".json.tmp";

    private final Path rootDir;
    private final SessionMessageCodec codec = new SessionMessageCodec();

    /**
     * @param rootDir 会话 JSON 文件根目录
     */
    public FileJsonChatMemoryRepository(Path rootDir) {
        this.rootDir = rootDir;
    }

    @Override
    public List<String> findConversationIds() {
        if (!Files.isDirectory(rootDir)) {
            return List.of();
        }
        List<String> ids = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(rootDir, "*" + JSON_SUFFIX)) {
            for (Path file : stream) {
                String filename = file.getFileName().toString();
                if (filename.endsWith(JSON_SUFFIX) && !filename.endsWith(TMP_SUFFIX)) {
                    ids.add(filename.substring(0, filename.length() - JSON_SUFFIX.length()));
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("扫描会话目录失败: " + rootDir, ex);
        }
        return ids;
    }

    @Override
    public List<Message> findByConversationId(String conversationId) {
        Path file = resolveFile(conversationId);
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        try {
            String json = Files.readString(file, StandardCharsets.UTF_8);
            return codec.fromJson(json);
        } catch (IOException ex) {
            throw new IllegalStateException("读取会话文件失败: " + file, ex);
        }
    }

    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        Path target = resolveFile(conversationId);
        Path tmp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        try {
            Files.createDirectories(rootDir);
            Files.writeString(tmp, codec.toJson(messages), StandardCharsets.UTF_8);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            throw new IllegalStateException("写入会话文件失败: " + target, ex);
        }
    }

    @Override
    public void deleteByConversationId(String conversationId) {
        Path file = resolveFile(conversationId);
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            throw new IllegalStateException("删除会话文件失败: " + file, ex);
        }
    }

    /**
     * 校验 conversationId 仅含安全字符，并解析为根目录下的文件路径。
     *
     * @param conversationId 会话标识
     * @return 对应的 JSON 文件路径
     * @throws IllegalArgumentException id 含非法字符或路径穿越
     */
    Path resolveFile(String conversationId) {
        String safe = sanitize(conversationId);
        Path resolved = rootDir.resolve(safe + JSON_SUFFIX).normalize();
        if (!resolved.startsWith(rootDir.normalize())) {
            throw new IllegalArgumentException("非法 conversationId: " + conversationId);
        }
        return resolved;
    }

    static String sanitize(String conversationId) {
        if (conversationId == null || !SAFE_ID.matcher(conversationId).matches()) {
            throw new IllegalArgumentException("非法 conversationId: " + conversationId);
        }
        return conversationId;
    }
}
