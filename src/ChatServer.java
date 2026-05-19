import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.util.concurrent.*;
import java.util.logging.*;

public class ChatServer {

    private static final Logger LOG = Logger.getLogger(ChatServer.class.getName());

    private final ConcurrentHashMap<String, ClientHandler> registry =
            new ConcurrentHashMap<>();

    private final ExecutorService pool =
            Executors.newFixedThreadPool(ServerConfig.THREAD_POOL_SIZE);

    public void start() {
        try {
            Files.createDirectories(ServerConfig.STORAGE_DIR);
        } catch (IOException e) {
            LOG.severe("Cannot create storage dir: " + e.getMessage());
            return;
        }

        try (ServerSocket ss = new ServerSocket(ServerConfig.PORT, 50)) {
            LOG.info("Server listening on port " + ServerConfig.PORT);

            while (!Thread.currentThread().isInterrupted()) {
                Socket client = ss.accept();
                pool.submit(new ClientHandler(client, registry));
            }
        } catch (IOException e) {
            LOG.severe("Server error: " + e.getMessage());
        } finally {
            pool.shutdownNow();
        }
    }

    public static void main(String[] args) {
        new ChatServer().start();
    }
}
