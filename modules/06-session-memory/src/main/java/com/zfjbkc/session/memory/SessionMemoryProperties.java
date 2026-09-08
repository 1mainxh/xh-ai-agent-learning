package com.zfjbkc.session.memory;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 会话记忆持久化配置，支持 file / jdbc 两种存储后端。
 */
@ConfigurationProperties(prefix = "session.memory")
public class SessionMemoryProperties {

    private String store = "file";

    private final File file = new File();

    private final Jdbc jdbc = new Jdbc();

    public String getStore() {
        return store;
    }

    public void setStore(String store) {
        this.store = store;
    }

    public File getFile() {
        return file;
    }

    public Jdbc getJdbc() {
        return jdbc;
    }

    /**
     * 文件存储相关配置。
     */
    public static class File {

        private String directory = "data/session-memory";

        public String getDirectory() {
            return directory;
        }

        public void setDirectory(String directory) {
            this.directory = directory;
        }
    }

    /**
     * JDBC 存储相关配置。
     */
    public static class Jdbc {

        private String url = "jdbc:h2:file:./data/session-memory-h2/mem;DB_CLOSE_DELAY=-1";

        private String username = "sa";

        private String password = "";

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
