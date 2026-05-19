import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class ChatView {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

   
    private final TextField hostField  = new TextField("localhost");
    private final TextField portField  = new TextField("9090");
    private final TextField nameField  = new TextField();
    private final Button    connectBtn = new Button("Connect");
    private final Label     statusLbl  = new Label("Not connected");

    
    private final VBox       msgBox = new VBox(6);
    private final ScrollPane scroll = new ScrollPane(msgBox);

 
    private final TextField  inputField = new TextField();
    private final Button     sendBtn    = new Button("Send");
    private final Button     attachBtn  = new Button("📎");
    private final ProgressBar progBar   = new ProgressBar(0);

    private final ChatController ctrl;
    private final Stage          stage;
    private       String         localUser = "";

    ChatView(ChatController ctrl, Stage stage) {
        this.ctrl  = ctrl;
        this.stage = stage;
        ctrl.setView(this);
        wire();
        setControlsEnabled(false);
    }

    BorderPane build() {
        
        hostField.setPrefWidth(110);
        portField.setPrefWidth(55);
        nameField.setPromptText("Username");
        nameField.setPrefWidth(110);
        connectBtn.setStyle(btnStyle("#2563eb"));
        statusLbl.setStyle("-fx-font-size:11px;");

        HBox top = new HBox(6,
                lbl("Host:"), hostField,
                lbl("Port:"), portField,
                lbl("Name:"), nameField,
                connectBtn, statusLbl);
        top.setPadding(new Insets(8, 10, 8, 10));
        top.setAlignment(Pos.CENTER_LEFT);
        top.setStyle("-fx-background-color:#f1f5f9;" +
                     "-fx-border-color:#e2e8f0;-fx-border-width:0 0 1 0;");

        
        msgBox.setPadding(new Insets(10));
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color:white;-fx-background:white;");
        scroll.vvalueProperty().bind(msgBox.heightProperty());

      
        inputField.setPromptText("Type a message …");
        HBox.setHgrow(inputField, Priority.ALWAYS);
        sendBtn.setStyle(btnStyle("#2563eb"));
        attachBtn.setStyle(btnStyle("#64748b"));
        progBar.setVisible(false);
        progBar.setPrefWidth(100);

        HBox bottom = new HBox(6, inputField, sendBtn, attachBtn, progBar);
        bottom.setPadding(new Insets(8, 10, 8, 10));
        bottom.setAlignment(Pos.CENTER_LEFT);
        bottom.setStyle("-fx-background-color:#f8fafc;" +
                        "-fx-border-color:#e2e8f0;-fx-border-width:1 0 0 0;");

        BorderPane root = new BorderPane();
        root.setTop(top);
        root.setCenter(scroll);
        root.setBottom(bottom);
        root.setPrefSize(720, 500);
        return root;
    }

    private void wire() {
        connectBtn.setOnAction(e -> {
            String h = hostField.getText().trim();
            String p = portField.getText().trim();
            String n = nameField.getText().trim();
            if (h.isEmpty() || n.isEmpty()) { appendSystem("Enter host and username."); return; }
            int port;
            try { port = Integer.parseInt(p); }
            catch (NumberFormatException ex) { appendSystem("Invalid port."); return; }
            localUser = n;
            ctrl.connect(h, port, n);
        });

        sendBtn.setOnAction(e -> send());
        inputField.setOnAction(e -> send());

        attachBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Choose file to send");
            fc.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Images",    "*.png","*.jpg","*.jpeg","*.gif"),
                    new FileChooser.ExtensionFilter("PDF",       "*.pdf"),
                    new FileChooser.ExtensionFilter("Audio",     "*.mp3","*.wav","*.ogg"),
                    new FileChooser.ExtensionFilter("All files", "*.*"));
            File f = fc.showOpenDialog(stage);
            if (f != null) ctrl.sendFile(f);
        });
    }

    private void send() {
        String t = inputField.getText();
        if (t != null && !t.isBlank()) { ctrl.sendText(t); inputField.clear(); }
    }

    public void appendMessage(String sender, String text, Instant ts) {
        if ("SERVER".equals(sender)) { appendSystem(text); return; }

        boolean self = sender.equals(localUser);

        Label body = new Label(text);
        body.setWrapText(true);
        body.setMaxWidth(420);
        String bubbleColor = self ? "#2563eb" : "#e2e8f0";
        String textColor   = self ? "white"   : "#1e293b";
        String radius      = self ? "14 14 4 14" : "14 14 14 4";
        body.setStyle("-fx-background-color:" + bubbleColor + ";-fx-text-fill:" + textColor
                + ";-fx-padding:8 12;-fx-background-radius:" + radius
                + ";-fx-font-size:13px;");

        Label meta = new Label(sender + "  " + FMT.format(ts));
        meta.setStyle("-fx-font-size:10px;-fx-text-fill:#94a3b8;");

        VBox bubble = new VBox(3, body, meta);
        bubble.setAlignment(self ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        HBox row = new HBox(bubble);
        row.setAlignment(self ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        msgBox.getChildren().add(row);
    }

    public void appendFileLink(String sender, String fileName, Instant ts) {
    
        String lower = fileName.toLowerCase();
        String icon;
        if (lower.endsWith(".png") || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg") || lower.endsWith(".gif")) {
            icon = "🖼 ";
        } else if (lower.endsWith(".pdf")) {
            icon = "📄 ";
        } else if (lower.endsWith(".mp3") || lower.endsWith(".wav")
                || lower.endsWith(".ogg") || lower.endsWith(".m4a")) {
            icon = "🎵 ";
        } else {
            icon = "📎 ";
        }

        Button link = new Button(icon + fileName);
        link.setStyle(
                "-fx-background-color:#dbeafe;-fx-text-fill:#1d4ed8;" +
                "-fx-font-size:13px;-fx-padding:8 12;" +
                "-fx-background-radius:14 14 14 4;-fx-cursor:hand;" +
                "-fx-border-color:#93c5fd;-fx-border-radius:14 14 14 4;");
        link.setOnMouseEntered(e -> link.setStyle(
                "-fx-background-color:#bfdbfe;-fx-text-fill:#1d4ed8;" +
                "-fx-font-size:13px;-fx-padding:8 12;" +
                "-fx-background-radius:14 14 14 4;-fx-cursor:hand;" +
                "-fx-border-color:#93c5fd;-fx-border-radius:14 14 14 4;"));
        link.setOnMouseExited(e -> link.setStyle(
                "-fx-background-color:#dbeafe;-fx-text-fill:#1d4ed8;" +
                "-fx-font-size:13px;-fx-padding:8 12;" +
                "-fx-background-radius:14 14 14 4;-fx-cursor:hand;" +
                "-fx-border-color:#93c5fd;-fx-border-radius:14 14 14 4;"));

        
        link.setOnAction(e -> {
            File file = ServerConfig.STORAGE_DIR.resolve(fileName).toFile();
            if (!file.exists()) {
                appendSystem("File not found: " + fileName);
                return;
            }
            try {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(file);
                } else {
                    appendSystem("Cannot open file — Desktop not supported on this OS.");
                }
            } catch (Exception ex) {
                appendSystem("Could not open file: " + ex.getMessage());
            }
        });

        Label meta = new Label(sender + " shared a file  " + FMT.format(ts));
        meta.setStyle("-fx-font-size:10px;-fx-text-fill:#94a3b8;");

        VBox bubble = new VBox(4, link, meta);
        bubble.setAlignment(Pos.CENTER_LEFT);

        HBox row = new HBox(bubble);
        row.setAlignment(Pos.CENTER_LEFT);
        msgBox.getChildren().add(row);
    }

    public void appendSystem(String text) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-size:11px;-fx-text-fill:#64748b;" +
                     "-fx-padding:2 10;-fx-background-color:#f1f5f9;" +
                     "-fx-background-radius:8;");
        HBox row = new HBox(lbl);
        row.setAlignment(Pos.CENTER);
        msgBox.getChildren().add(row);
    }

    public void setStatus(String msg, boolean ok) {
        statusLbl.setText(msg);
        statusLbl.setTextFill(ok ? Color.web("#16a34a") : Color.web("#dc2626"));
    }

    public void setControlsEnabled(boolean on) {
        inputField.setDisable(!on);
        sendBtn.setDisable(!on);
        attachBtn.setDisable(!on);
        connectBtn.setDisable(on);
    }

    public void setProgress(boolean visible, double pct) {
        progBar.setVisible(visible);
        progBar.setProgress(pct);
    }

    private static Label lbl(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-font-size:11px;-fx-text-fill:#64748b;");
        return l;
    }

    private static String btnStyle(String hex) {
        return "-fx-background-color:" + hex + ";-fx-text-fill:white;" +
               "-fx-font-weight:bold;-fx-background-radius:6;-fx-padding:4 12;";
    }
}
