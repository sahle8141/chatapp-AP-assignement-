import java.io.*;
import java.net.Socket;
import java.nio.file.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.*;

public class ClientHandler implements Runnable {

    private static final Logger LOG = Logger.getLogger(ClientHandler.class.getName());

    private String username;
    private final Socket socket;

    private ObjectOutputStream out;
    private ObjectInputStream  in;

    private final ConcurrentHashMap<String, ClientHandler> registry;

  
    private FileOutputStream     activeFileOut;
    private BufferedOutputStream activeFileBuf;
    private String               activeFileName;
    private long                 bytesReceived;
    private long                 expectedSize;

    public ClientHandler(Socket socket,
                         ConcurrentHashMap<String, ClientHandler> registry) {
        this.socket   = socket;
        this.registry = registry;
    }

    @Override
    public void run() {
        try {
           
            out = new ObjectOutputStream(
                    new BufferedOutputStream(socket.getOutputStream()));
            out.flush();

            in = new ObjectInputStream(
                    new BufferedInputStream(socket.getInputStream()));

            MessagePacket hello = (MessagePacket) in.readObject();
            if (hello.getType() != PacketType.CONNECT) return;

            username = hello.getSenderName();
            registry.put(username, this);
            LOG.info("[+] " + username + " (total: " + registry.size() + ")");
            broadcastText("SERVER", username + " joined the chat.");

            while (true) {
                MessagePacket pkt = (MessagePacket) in.readObject();
                dispatch(pkt);
            }

        } catch (EOFException | java.net.SocketException ignored) {
        } catch (IOException | ClassNotFoundException e) {
            LOG.warning(username + ": " + e.getMessage());
        } finally {
            cleanUp();
        }
    }

    private void dispatch(MessagePacket pkt) throws IOException {
        switch (pkt.getType()) {
            case TEXT_MSG   -> handleText(pkt);
            case FILE_META  -> handleFileMeta(pkt);
            case FILE_CHUNK -> handleFileChunk(pkt);
            case DISCONNECT -> throw new EOFException("graceful");
            default         -> {}
        }
    }

    private void handleText(MessagePacket pkt) {
        if ("ALL".equalsIgnoreCase(pkt.getRecipient())) {
            broadcastText(pkt.getSenderName(), pkt.getTextBody());
        } else {
            sendDirect(pkt.getRecipient(), pkt);
            if (!pkt.getRecipient().equalsIgnoreCase(username))
                sendDirect(username, pkt);
        }
    }

    private void handleFileMeta(MessagePacket pkt) throws IOException {
        closeActiveFile();
        activeFileName = sanitise(pkt.getFileName());
        expectedSize   = pkt.getFileSize();
        bytesReceived  = 0;

        Path dest = ServerConfig.STORAGE_DIR.resolve(activeFileName);
        activeFileOut = new FileOutputStream(dest.toFile());
        activeFileBuf = new BufferedOutputStream(activeFileOut, ServerConfig.CHUNK_SIZE);

        broadcastText("SERVER", username + " is uploading \"" + activeFileName
                + "\" (" + humanSize(expectedSize) + ")");
    }

    private void handleFileChunk(MessagePacket pkt) throws IOException {
        if (activeFileBuf == null) return;

        byte[] chunk = pkt.getPayload();
        if (chunk != null) {
            activeFileBuf.write(chunk, 0, chunk.length);
            bytesReceived += chunk.length;
        }

        if (pkt.isLastChunk()) {
            closeActiveFile();
            LOG.info("Saved: " + activeFileName + " (" + bytesReceived + " bytes)");
           
            broadcastText("SERVER", "FILE_READY:" + activeFileName + "|" + username);
            activeFileName = null;
            bytesReceived  = 0;
            expectedSize   = 0;
        }
    }

    private void broadcastText(String sender, String text) {
        MessagePacket pkt = MessagePacket.textMessage(sender, "ALL", text);
        registry.values().forEach(h -> h.sendPacket(pkt));
    }

    private void sendDirect(String target, MessagePacket pkt) {
        ClientHandler h = registry.get(target);
        if (h != null) h.sendPacket(pkt);
        else sendPacket(MessagePacket.textMessage("SERVER", username,
                "'" + target + "' is not online."));
    }

    public void sendPacket(MessagePacket pkt) {
        synchronized (out) {
            try { out.writeObject(pkt); out.flush(); out.reset(); }
            catch (IOException e) { LOG.warning("Send failed to " + username); }
        }
    }

    private void cleanUp() {
        if (username != null) {
            registry.remove(username);
            broadcastText("SERVER", username + " left the chat.");
            LOG.info("[-] " + username + " (total: " + registry.size() + ")");
        }
        closeActiveFile();
        closeQ(in); closeQ(out); closeQ(socket);
    }

    private void closeActiveFile() {
        if (activeFileBuf != null) {
            try { activeFileBuf.flush(); } catch (IOException ignored) {}
            closeQ(activeFileBuf);
            closeQ(activeFileOut);
            activeFileBuf = null;
            activeFileOut = null;
        }
    }

    private static void closeQ(Closeable c) {
        if (c != null) try { c.close(); } catch (IOException ignored) {}
    }

    private static String sanitise(String name) {
        return Paths.get(name).getFileName().toString()
                .replaceAll("[^a-zA-Z0-9._\\-]", "_");
    }

    private static String humanSize(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format("%.1f KB", b / 1024.0);
        return String.format("%.1f MB", b / (1024.0 * 1024));
    }
}
