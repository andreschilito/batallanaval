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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Prueba la pantalla FXML en el hilo de JavaFX sin abrir una ventana. */
class PlacementViewTest {
    @Test
    void dragFleetAndPlayFirstTurn() throws Exception {
        CountDownLatch playerTurn = new CountDownLatch(1);
        FutureTask<Void> test = new FutureTask<>(() -> {
            Parent root = FXMLLoader.load(Main.class.getResource("fxml/placement.fxml"));
            new Scene(root);
            root.applyCss();
            root.layout();
            Button startButton = (Button) root.lookup("#startButton");
            VBox shipList = (VBox) root.lookup("#shipList");
            Node board = root.lookup("#boardPane");
            Node opponent = root.lookup("#opponentPane");
            assertFalse(opponent.isVisible());
            assertTrue(startButton.isDisabled());

            // Una nave horizontal por fila, de mayor a menor.
            int row = 0;
            for (int type = 0; type < 4; type++) {
                for (int i = 0; i <= type; i++) {
                    Node card = shipList.getChildren().get(type);
                    Point2D destination = board.localToScene(80, 44 + 36 * row++);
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
            root.applyCss();
            root.layout();
            assertFalse(shipList.getParent().isVisible());
            assertTrue(opponent.isVisible());
            Label phase = (Label) root.lookup("#phase");
            Label message = (Label) root.lookup("#message");
            assertEquals("Tu turno", phase.getText());
            click(opponent, 0, 0);
            assertEquals("Tu disparo en A1 · Tocado", message.getText());
            click(opponent, 0, 0);
            assertTrue(message.getText().contains("Ya disparaste"));
            click(opponent, 0, 5);
            assertEquals("Tu disparo en F1 · Hundido", message.getText());
            assertEquals("1 / 10 hundidos", ((Label) root.lookup("#detail")).getText());
            click(opponent, 0, 9);
            assertEquals("Tu disparo en J1 · Agua", message.getText());
            assertEquals("Turno de la máquina", phase.getText());
            assertTrue(opponent.isMouseTransparent());
            click(opponent, 0, 1);
            assertEquals("Tu disparo en J1 · Agua", message.getText());
            // La flota comienza en B, así que el primer tiro rival en A1 será agua.
            phase.textProperty().addListener((observable, previous, current) -> {
                if (current.equals("Tu turno") && !opponent.isMouseTransparent()
                        && ((Label) root.lookup("#computerMessage")).getText().equals("Rival en A1 · Agua")) {
                    playerTurn.countDown();
                }
            });
            return null;
        });
        Platform.startup(test);
        try {
            test.get(15, TimeUnit.SECONDS);
            assertTrue(playerTurn.await(5, TimeUnit.SECONDS), "La máquina debe devolver el turno");
        } finally {
            Platform.exit();
        }
    }

    private void click(Node target, int row, int column) {
        Point2D point = target.localToScene(44 + 36 * column, 44 + 36 * row);
        target.fireEvent(mouseEvent(MouseEvent.MOUSE_CLICKED, point));
    }

    private MouseEvent mouseEvent(javafx.event.EventType<MouseEvent> type, Point2D point) {
        return new MouseEvent(type, point.getX(), point.getY(), 0, 0, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, false, false, false, null);
    }
}
