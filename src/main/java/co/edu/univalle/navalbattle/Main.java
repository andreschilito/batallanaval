package co.edu.univalle.navalbattle;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

/** Punto de entrada de la aplicación. */
public class Main extends Application {
    /** JavaFX crea la aplicación antes de llamar a start. */
    public Main() {}

    @Override
    public void start(Stage window) throws IOException {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("fxml/placement.fxml"));
        window.setScene(new Scene(loader.load()));
        window.setTitle("Batalla Naval");
        window.setMinWidth(940);
        window.setMinHeight(690);
        window.show();
    }

    /**
     * Arranca la aplicación.
     * @param args argumentos de inicio de JavaFX
     */
    public static void main(String[] args) {
        launch(args);
    }
}
