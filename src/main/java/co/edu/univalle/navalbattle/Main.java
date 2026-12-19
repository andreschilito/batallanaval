package co.edu.univalle.navalbattle;

import co.edu.univalle.navalbattle.controller.PlacementController;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Optional;

/** Punto de entrada de la aplicación. */
public class Main extends Application {
    /** JavaFX crea la aplicación antes de llamar a start. */
    public Main() {}

    @Override
    public void start(Stage window) throws IOException {
        String nickname = requestNickname();
        if (nickname == null) {
            Platform.exit();
            return;
        }

        FXMLLoader loader = new FXMLLoader(Main.class.getResource("fxml/placement.fxml"));
        window.setScene(new Scene(loader.load()));
        PlacementController controller = loader.getController();
        controller.setNickname(nickname);
        window.setTitle("Batalla Naval");
        window.setMinWidth(940);
        window.setMinHeight(690);
        window.show();
    }

    /** Pide un nickname no vacío antes de comenzar la colocación. */
    private String requestNickname() {
        while (true) {
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Batalla Naval");
            dialog.setHeaderText("Nuevo juego");
            dialog.setContentText("Nickname:");
            Optional<String> result = dialog.showAndWait();
            if (result.isEmpty()) return null;
            String nickname = result.get().trim();
            if (!nickname.isEmpty()) return nickname;
        }
    }

    /**
     * Arranca la aplicación.
     * @param args argumentos de inicio de JavaFX
     */
    public static void main(String[] args) {
        launch(args);
    }
}
