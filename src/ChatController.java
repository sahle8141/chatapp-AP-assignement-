import javafx.application.Platform;
import javafx.concurrent.Task;

import java.io.File;
import java.util.logging.*;

public class ChatController {

    private static final Logger LOG = Logger.getLogger(ChatController.class.getName());

    private NetworkClient network;
    private ChatView      view;

    void setView(ChatView view) { this.view = view; }

    void connect(String host, int port, String username) {
        view.setStatus("Connecting…", false);

        network = new NetworkClient(host, port, username,
                this::onPacket, this::onDisconnected);

        Task<Void> task = new Task<>() {
            @Override protected Void call() throws Exception {
                network.connect();
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            view.setStatus("Connected as " + username, true);
            view.setControlsEnabled(true);
        });
        task.setOnFailed(e -> {
            view.setStatus("Failed: " + task.getException().getMessage(), false);
            LOG.log(Level.WARNING, "Connect failed", task.getException());
        });

        Thread t = new Thread(task, "ConnectTask");
        t.setDaemon(true);
        t.start();
    }

    void sendText(String text) {
        if (network == null || !network.isConnected() || text.isBlank()) return;
        network.sendPacket(
                MessagePacket.textMessage(network.getUsername(), "ALL", text.trim()));
    }

    void sendFile(File file) {
        if (file == null || network == null || !network.isConnected()) return;
        view.appendSystem("Uploading: " + file.getName() + " …");
        view.setProgress(true, 0);

        Task<Void> task = new Task<>() {
            @Override protected Void call() throws Exception {
                network.sendFile(file, pct ->
                        Platform.runLater(() -> view.setProgress(true, pct)));
                return null;
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            view.setProgress(false, 1);
            view.appendSystem("Upload complete: " + file.getName());
        }));
        task.setOnFailed(e -> Platform.runLater(() -> {
            view.setProgress(false, 0);
            view.appendSystem("Upload failed: " + task.getException().getMessage());
        }));

        Thread t = new Thread(task, "UploadTask");
        t.setDaemon(true);
        t.start();
    }

    void disconnect() {
        if (network != null) network.disconnect();
    }

    private void onPacket(MessagePacket pkt) {
        switch (pkt.getType()) {
            case TEXT_MSG -> {
                String body = pkt.getTextBody();
                if (body != null && body.startsWith("FILE_READY:")) {
                    // Format: FILE_READY:<fileName>|<uploaderName>
                    String payload  = body.substring("FILE_READY:".length());
                    String[] parts  = payload.split("\\|", 2);
                    String fileName = parts[0];
                    String uploader = parts.length > 1 ? parts[1] : "someone";
                    Platform.runLater(() ->
                            view.appendFileLink(uploader, fileName, pkt.getTimestamp()));
                } else {
                    Platform.runLater(() ->
                            view.appendMessage(pkt.getSenderName(), body,
                                    pkt.getTimestamp()));
                }
            }
            case FILE_META -> Platform.runLater(() ->
                    view.appendSystem(pkt.getSenderName()
                            + " is uploading \"" + pkt.getFileName() + "\" …"));
            default -> {}
        }
    }

    private void onDisconnected() {
        Platform.runLater(() -> {
            view.setStatus("Disconnected", false);
            view.setControlsEnabled(false);
            view.appendSystem("⚠ Connection lost.");
        });
    }
}
