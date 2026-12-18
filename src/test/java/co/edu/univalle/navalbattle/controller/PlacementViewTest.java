package co.edu.univalle.navalbattle.controller;

import co.edu.univalle.navalbattle.Main;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.Test;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Prueba la pantalla FXML en el hilo de JavaFX sin abrir una ventana. */
class PlacementViewTest {
    @Test
    void dragFleetAndLockBoard() throws Exception {
        FutureTask<Void> test = new FutureTask<>(() -> {
            Parent root = FXMLLoader.load(Main.class.getResource("fxml/placement.fxml"));
            new Scene(root);
            root.applyCss();
            root.layout();
            Button startButton = (Button) root.lookup("#startButton");
            VBox shipList = (VBox) root.lookup("#shipList");
            Node board = root.lookup("#boardPane");
            assertTrue(startButton.isDisabled());

            // Una nave horizontal por fila, de mayor a menor.
            int row = 0;
            for (int type = 0; type < 4; type++) {
                for (int i = 0; i <= type; i++) {
                    Node card = shipList.getChildren().get(type);
                    Point2D destination = board.localToScene(44, 44 + 36 * row++);
                    card.fireEvent(mouseEvent(MouseEvent.MOUSE_PRESSED, card.localToScene(10,10)));
                    card.fireEvent(mouseEvent(MouseEvent.MOUSE_DRAGGED, destination));
                    card.fireEvent(mouseEvent(MouseEvent.MOUSE_RELEASED, destination));
                    root.applyCss();
                    root.layout();
                }
            }

            assertFalse(startButton.isDisabled());
            startButton.fire();
            assertTrue(startButton.isDisabled());
            assertTrue(root.lookup("#inventory").isDisabled());
            assertTrue(root.lookup("#clearBoard").isDisabled());
            assertTrue(board.isMouseTransparent());
            assertEquals("FLOTA CONFIRMADA", ((Label) root.lookup("#phase")).getText());
            return null;
        });
        Platform.startup(test);
        try {
            test.get(15, TimeUnit.SECONDS);
        } finally {
            Platform.exit();
        }
    }

    private MouseEvent mouseEvent(javafx.event.EventType<MouseEvent> type, Point2D point) {
        return new MouseEvent(type, point.getX(), point.getY(), 0, 0, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, false, false, false, null);
    }
}
