package co.edu.univalle.navalbattle;

import co.edu.univalle.navalbattle.controller.PlacementController;
import co.edu.univalle.navalbattle.controller.StartupService;
import co.edu.univalle.navalbattle.exception.PersistenceException;
import co.edu.univalle.navalbattle.persistence.GameRepository;
import co.edu.univalle.navalbattle.persistence.SavedGame;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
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
        StartupService startup = new StartupService(new GameRepository());
        StartupService.Status status = startup.inspect();
        SavedGame savedToResume = null;
        String nickname = null;
        boolean startNew = false;

        switch (status.state()) {
            case NO_SAVE -> startNew = true;
            case ACTIVE -> {
                Choice choice = askWhatToDo(status);
                if (choice == Choice.CONTINUE) {
                    savedToResume = status.savedGame();
                } else if (choice == Choice.NEW_GAME) {
                    startNew = true;
                } else {
                    // Cerrar el diálogo conserva el guardado y no inicia nada.
                    Platform.exit();
                    return;
                }
            }
            case FINISHED -> {
                showMessage(Alert.AlertType.INFORMATION, "Partida anterior terminada",
                        status.message() + "\nNo se puede continuar. Inicia una partida nueva.");
                startNew = true;
            }
            case CORRUPT -> {
                showMessage(Alert.AlertType.ERROR, "No se pudo cargar la partida",
                        status.message() + "\nPuedes iniciar una partida nueva.");
                startNew = true;
            }
        }

        if (startNew) {
            nickname = requestNickname();
            if (nickname == null) {
                Platform.exit();
                return;
            }
            try {
                startup.discardSavedGame();
            } catch (PersistenceException error) {
                showMessage(Alert.AlertType.ERROR, "No se pudo iniciar una partida nueva",
                        "No se pudo eliminar el guardado anterior: " + error.getMessage());
                Platform.exit();
                return;
            }
        }

        FXMLLoader loader = new FXMLLoader(Main.class.getResource("fxml/placement.fxml"));
        window.setScene(new Scene(loader.load()));
        PlacementController controller = loader.getController();
        if (savedToResume != null) {
            controller.resumeGame(savedToResume);
        } else {
            controller.setNickname(nickname);
        }
        window.setTitle("Batalla Naval");
        window.setMinWidth(940);
        window.setMinHeight(690);
        window.show();
    }

    /** Acción elegida cuando existe una partida activa guardada. */
    private enum Choice { CONTINUE, NEW_GAME, CANCEL }

    /** Pregunta si se continúa la partida guardada o se inicia una nueva. */
    private Choice askWhatToDo(StartupService.Status status) {
        SavedGame saved = status.savedGame();
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION);
        dialog.setTitle("Batalla Naval");
        dialog.setHeaderText("Partida guardada encontrada");
        dialog.setContentText(status.message()
                + "\nProgreso: " + saved.playerSunkShips() + " barcos rivales hundidos y "
                + saved.computerSunkShips() + " barcos propios hundidos."
                + "\n¿Quieres continuar la partida o iniciar una nueva?");

        ButtonType continueButton = new ButtonType("Continuar partida", ButtonBar.ButtonData.YES);
        ButtonType newButton = new ButtonType("Iniciar partida nueva", ButtonBar.ButtonData.NO);
        ButtonType cancelButton = new ButtonType("Salir", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getButtonTypes().setAll(continueButton, newButton, cancelButton);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() == cancelButton) return Choice.CANCEL;
        if (result.get() == continueButton) return Choice.CONTINUE;
        return Choice.NEW_GAME;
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

    /** Muestra un aviso comprensible sin ocultar el problema. */
    private void showMessage(Alert.AlertType type, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle("Batalla Naval");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    /**
     * Arranca la aplicación.
     * @param args argumentos de inicio de JavaFX
     */
    public static void main(String[] args) {
        launch(args);
    }
}
