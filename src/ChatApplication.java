import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ChatApplication extends Application {

    @Override
    public void start(Stage stage) {
        ChatController ctrl = new ChatController();
        ChatView       view = new ChatView(ctrl, stage);

        stage.setTitle("Java Chat");
        stage.setScene(new Scene(view.build()));
        stage.setOnCloseRequest(e -> { ctrl.disconnect(); Platform.exit(); });
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
