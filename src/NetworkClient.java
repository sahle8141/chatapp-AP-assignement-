import java.io.*;
import java.net.Socket;
import java.util.function.Consumer;
import java.util.logging.*;

public class NetworkClient {

    private static final Logger LOG = Logger.getLogger(NetworkClient.class.getName());

    private Socket             socket;
    private ObjectOutputStream out;
    private ObjectInputStream  in;

    private final String                  username;
    private final String                  host;
    private final int                     port;
    private final Consumer<MessagePacket> onPacketReceived;
    private final Runnable                onDisconnected;

    private volatile boolean running = false;

    public NetworkClient(String host, int port, String username,
                         Consumer<MessagePacket> onPacketReceived,
                         Runnable onDisconnected) {
        this.host             = host;
        this.port             = port;
        this.username         = username;
        this.onPacketReceived = onPacketReceived;
        this.onDisconnected   = onDisconnected;
    }

    public void connect() throws IOException {
        socket = new Socket(host, port);
        socket.setTcpNoDelay(true);

        
        out = new ObjectOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        out.flush();
        in  = new ObjectInputStream(new BufferedInputStream(socket.getInputStream()));

        sendPacket(MessagePacket.connect(username));
        running = true;

        Thread t = new Thread(this::listenLoop, "Listener-" + username);
        t.setDaemon(true);
        t.start();
    }

    private void listenLoop() {
        try {
            while (running) {
                MessagePacket pkt = (MessagePacket) in.readObject();
                onPacketReceived.accept(pkt);
            }
        } catch (EOFException | java.net.SocketException e) {
            if (running) onDisconnected.run();
        } catch (IOException | ClassNotFoundException e) {
            if (running) { LOG.warning("Listener: " + e.getMessage()); onDisconnected.run(); }
        } finally {
            running = false;
        }
    }

    public void sendPacket(MessagePacket pkt) {
        synchronized (out) {
            try { out.writeObject(pkt); out.flush(); out.reset(); }
            catch (IOException e) { LOG.warning("Send: " + e.getMessage()); }
        }
    }

    public void sendFile(File file, Consumer<Double> progress) throws IOException {
        long size  = file.length();
        int  chunk = ServerConfig.CHUNK_SIZE;

        sendPacket(MessagePacket.fileMeta(username, file.getName(), size));

        try (BufferedInputStream bis =
                     new BufferedInputStream(new FileInputStream(file), chunk)) {
            byte[] buf  = new byte[chunk];
            int    idx  = 0;
            long   sent = 0;
            int    n;

            while ((n = bis.read(buf)) != -1) {
                byte[] data = new byte[n];
                System.arraycopy(buf, 0, data, 0, n);
                sent += n;
                boolean last = (sent >= size);
                sendPacket(MessagePacket.fileChunk(username, file.getName(), data, idx++, last));
                progress.accept(size > 0 ? (double) sent / size : 1.0);
            }
        }
    }

    public void disconnect() {
        running = false;
        try { sendPacket(MessagePacket.disconnect(username)); } catch (Exception ignored) {}
        closeQ(in); closeQ(out); closeQ(socket);
    }

    private static void closeQ(Closeable c) {
        if (c != null) try { c.close(); } catch (IOException ignored) {}
    }

    public boolean isConnected() { return running; }
    public String  getUsername() { return username; }
}
