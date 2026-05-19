import java.nio.file.Path;
import java.nio.file.Paths;

public final class ServerConfig {
    private ServerConfig() {}

    public static final int  PORT             = 9090;
    public static final int  THREAD_POOL_SIZE = 50;
    public static final int  CHUNK_SIZE       = 8 * 1024;   // 8 KB
    public static final Path STORAGE_DIR      = Paths.get("server_storage");
}
