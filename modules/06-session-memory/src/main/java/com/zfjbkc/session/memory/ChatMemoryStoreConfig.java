package com.zfjbkc.session.memory;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.HsqldbChatMemoryRepositoryDialect;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.nio.file.Path;

/**
 * 按 {@code session.memory.store} 条件装配唯一的 {@link ChatMemoryRepository}，并据此构建窗口 {@link ChatMemory}。
 *
 * <p>H2 在 classpath 上时由启动类排除 DataSource / JDBC Memory 自动配置，避免 file 模式被强制拉起库。
 */
@Configuration
@EnableConfigurationProperties(SessionMemoryProperties.class)
public class ChatMemoryStoreConfig {

    /**
     * 把当前激活的仓库接到滑动窗口记忆上，窗口大小与 Week 6 约定一致。
     *
     * @param chatMemoryRepository file 或 jdbc 其中之一
     * @return 最多保留 20 条消息的 ChatMemory
     */
    @Bean
    ChatMemory chatMemory(ChatMemoryRepository chatMemoryRepository) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(chatMemoryRepository)
                .maxMessages(20)
                .build();
    }

    /**
     * 默认 file 存储：每个 conversationId 对应一个 JSON 文件。
     */
    @Configuration
    @ConditionalOnProperty(name = "session.memory.store", havingValue = "file", matchIfMissing = true)
    static class FileStoreConfiguration {

        /**
         * @param props        绑定 {@code session.memory.*}
         * @param projectRoot  仓库根；相对目录会解析到其下
         * @return 文件仓库
         */
        @Bean
        ChatMemoryRepository chatMemoryRepository(SessionMemoryProperties props,
                @Value("${llm.project-root:}") String projectRoot) {
            Path dir = resolveDir(props.getFile().getDirectory(), projectRoot);
            return new FileJsonChatMemoryRepository(dir);
        }
    }

    /**
     * jdbc 存储：仅此时创建 H2 {@link DataSource} 与官方 {@link JdbcChatMemoryRepository}。
     */
    @Configuration
    @ConditionalOnProperty(name = "session.memory.store", havingValue = "jdbc")
    static class JdbcStoreConfiguration {

        /**
         * @param props JDBC URL / 账号
         * @return H2 DataSource
         */
        @Bean
        DataSource dataSource(SessionMemoryProperties props) {
            return DataSourceBuilder.create()
                    .url(props.getJdbc().getUrl())
                    .username(props.getJdbc().getUsername())
                    .password(props.getJdbc().getPassword())
                    .driverClassName("org.h2.Driver")
                    .build();
        }

        /**
         * Spring AI 1.0.1 的 builder 需要 {@code jdbcTemplate}；H2 URL 无法被方言探测识别，须显式 HSQL 方言。
         *
         * <p>自动配置已排除，因此在此执行官方 {@code schema-hsqldb.sql}（1.0.1 无 {@code schema-h2.sql}）。
         *
         * @param dataSource H2 数据源
         * @return JDBC 仓库
         */
        @Bean
        ChatMemoryRepository chatMemoryRepository(DataSource dataSource) {
            initializeH2Schema(dataSource);
            return JdbcChatMemoryRepository.builder()
                    .jdbcTemplate(new JdbcTemplate(dataSource))
                    .dialect(new HsqldbChatMemoryRepositoryDialect())
                    .build();
        }

        /**
         * 执行官方 HSQL 建表脚本；H2 兼容 {@code LONGVARCHAR}。已存在表时忽略错误。
         *
         * @param dataSource 目标库
         */
        static void initializeH2Schema(DataSource dataSource) {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(new ClassPathResource(
                    "org/springframework/ai/chat/memory/repository/jdbc/schema-hsqldb.sql"));
            populator.setContinueOnError(true);
            populator.execute(dataSource);
        }
    }

    /**
     * 相对路径相对 {@code llm.project-root} 解析；已是绝对路径则原样使用。
     *
     * @param directory   配置中的目录
     * @param projectRoot 仓库根，可空
     * @return 规范化后的目录
     */
    static Path resolveDir(String directory, String projectRoot) {
        Path dir = Path.of(directory);
        if (dir.isAbsolute()) {
            return dir.normalize();
        }
        if (StringUtils.hasText(projectRoot)) {
            return Path.of(projectRoot).resolve(directory).normalize();
        }
        return dir.toAbsolutePath().normalize();
    }
}
