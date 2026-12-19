package co.edu.univalle.navalbattle.controller;

import co.edu.univalle.navalbattle.Main;
import co.edu.univalle.navalbattle.model.Board;
import co.edu.univalle.navalbattle.model.DemoOpponent;
import co.edu.univalle.navalbattle.model.Game;
import co.edu.univalle.navalbattle.model.OpponentStrategy;
import co.edu.univalle.navalbattle.model.Ship;
import co.edu.univalle.navalbattle.persistence.GameRepository;
import co.edu.univalle.navalbattle.persistence.SavedGame;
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
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Prueba la pantalla FXML en el hilo de JavaFX sin abrir una ventana. */
class PlacementViewTest {
    @TempDir
    Path saveDirectory;

    @BeforeAll
    static void startJavaFx() {
        Platform.startup(() -> {});
    }

    @AfterAll
    static void stopJavaFx() {
        Platform.exit();
    }

    private Parent loadView() throws java.io.IOException {
        return loadView(new DemoOpponent());
    }

    private record LoadedView(Parent root, PlacementController controller) {}

    private LoadedView loadLoadedView(OpponentStrategy strategy, String nickname) throws java.io.IOException {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("fxml/placement.fxml"));
        loader.setControllerFactory(type ->
                new PlacementController(strategy, new GameRepository(saveDirectory)));
        Parent root = loader.load();
        PlacementController controller = loader.getController();
        if (nickname != null) controller.setNickname(nickname);
        new Scene(root);
        root.applyCss();
        root.layout();
        return new LoadedView(root, controller);
    }

    private Parent loadView(OpponentStrategy strategy) throws java.io.IOException {
        return loadLoadedView(strategy, "Prueba").root();
    }

    private Parent loadDefaultView() throws java.io.IOException {
        Parent root = FXMLLoader.load(Main.class.getResource("fxml/placement.fxml"));
        new Scene(root);
        root.applyCss();
        root.layout();
        return root;
    }

    @Test
    void defaultControllerPreviewsCompleteRandomFleet() throws Exception {
        FutureTask<Void> test = new FutureTask<>(() -> {
            Parent root = loadDefaultView();
            Node opponent = root.lookup("#opponentPane");
            ((Button) root.lookup("#previewButton")).fire();
            root.applyCss();
            root.layout();
            assertTrue(opponent.isVisible());
            assertEquals(10, opponent.lookupAll("Polygon").size());
            assertEquals(20, opponent.lookupAll("Circle").size());
            return null;
        });
        Platform.runLater(test);
        test.get(10, TimeUnit.SECONDS);
    }

    @Test
    void previewIsReadOnlyAndPreservesPlacement() throws Exception {
        FutureTask<Void> test = new FutureTask<>(() -> {
            Parent root = loadView();
            Button preview = (Button) root.lookup("#previewButton");
            Node opponent = root.lookup("#opponentPane");
            Node board = root.lookup("#boardPane");
            VBox shipList = (VBox) root.lookup("#shipList");
            drag(shipList.getChildren().get(0), board, 1, 2);
            for (int i = 0; i < 2; i++) {
                preview.fire();
                root.applyCss();
                root.layout();
                assertTrue(opponent.isVisible());
                assertTrue(opponent.isMouseTransparent());
                assertFalse(root.lookup("#inventory").isVisible());
                assertTrue(root.lookup("#startButton").isDisabled());
                assertTrue(root.lookup("#clearBoard").isDisabled());
                assertEquals(10, opponent.lookupAll("Polygon").size());
                assertEquals(20, opponent.lookupAll("Circle").size());
                click(opponent, 0, 0);
                assertEquals(20, opponent.lookupAll("Circle").size());
                preview.fire();
                assertFalse(opponent.isVisible());
                assertTrue(root.lookup("#inventory").isVisible());
                assertFalse(board.isMouseTransparent());
                assertFalse(root.lookup("#clearBoard").isDisabled());
                assertEquals(1, board.lookupAll("Polygon").size());
                assertEquals("1 / 10 colocados", ((Label) root.lookup("#counter")).getText());
            }
            return null;
        });
        Platform.runLater(test);
        test.get(10, TimeUnit.SECONDS);
    }

    @Test
    void dragFleetAndPlayFirstTurn() throws Exception {
        CountDownLatch playerTurn = new CountDownLatch(1);
        GameRepository repository = new GameRepository(saveDirectory);
        FutureTask<Void> test = new FutureTask<>(() -> {
            Parent root = loadView();
            Button startButton = (Button) root.lookup("#startButton");
            VBox shipList = (VBox) root.lookup("#shipList");
            Node board = root.lookup("#boardPane");
            Node opponent = root.lookup("#opponentPane");
            assertFalse(opponent.isVisible());
            assertTrue(startButton.isDisabled());

            placeFleet(root);

            assertFalse(startButton.isDisabled());
            Button preview = (Button) root.lookup("#previewButton");
            preview.fire();
            assertEquals(10, opponent.lookupAll("Polygon").size());
            startButton.fire();
            assertFalse(preview.isVisible());
            assertTrue(preview.isDisabled());
            assertFalse(opponent.isMouseTransparent());
            assertTrue(opponent.lookupAll("Polygon").isEmpty());
            preview.fire();
            assertTrue(opponent.lookupAll("Polygon").isEmpty());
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
            SavedGame afterPlayerShot = repository.load().orElseThrow();
            assertEquals("Prueba", afterPlayerShot.nickname());
            assertEquals(Game.Turn.PLAYER, afterPlayerShot.game().getTurn());
            assertTrue(afterPlayerShot.game().getOpponentBoard().wasShot(0, 0));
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
        Platform.runLater(test);
        test.get(15, TimeUnit.SECONDS);
        assertTrue(playerTurn.await(5, TimeUnit.SECONDS), "La máquina debe devolver el turno");
        SavedGame afterComputerShot = repository.load().orElseThrow();
        assertEquals("Prueba", afterComputerShot.nickname());
        assertEquals(Game.Turn.PLAYER, afterComputerShot.game().getTurn());
        assertEquals(1, afterComputerShot.playerSunkShips());
        assertEquals(0, afterComputerShot.computerSunkShips());
        assertTrue(afterComputerShot.game().getOpponentBoard().wasShot(0, 0));
        assertTrue(afterComputerShot.game().getOpponentBoard().wasShot(0, 5));
        assertTrue(afterComputerShot.game().getOpponentBoard().wasShot(0, 9));
        assertTrue(afterComputerShot.game().getPlayerBoard().wasShot(0, 0));
    }

    @Test
    void savesFinishedGameAfterWinningShot() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        FutureTask<Void> test = new FutureTask<>(() -> {
            Parent root = loadView();
            placeFleet(root);
            Node opponent = root.lookup("#opponentPane");
            ((Button) root.lookup("#startButton")).fire();

            Board demo = new DemoOpponent().createBoard();
            for (Ship ship : demo.getFleet()) {
                for (int section = 0; section < ship.getType().length; section++) {
                    click(opponent, ship.row(section), ship.column(section));
                }
            }

            root.applyCss();
            root.layout();
            assertTrue(((Label) root.lookup("#phase")).getText().contains("Ganaste"));
            SavedGame saved = repository.load().orElseThrow();
            assertTrue(saved.isFinished());
            assertEquals(Game.Turn.WON, saved.game().getTurn());
            assertEquals(10, saved.playerSunkShips());
            Parent next = restart(root);
            assertTrue(next.lookup("#inventory").isVisible());
            assertFalse(repository.hasSave());
            return null;
        });
        Platform.runLater(test);
        test.get(10, TimeUnit.SECONDS);
    }

    @Test
    void resumesActiveSaveRestoringBothBoardsAndPlayerTurn() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        Game game = newGame();
        game.shoot(Game.Turn.PLAYER, 0, 0);
        game.shoot(Game.Turn.PLAYER, 0, 9);
        game.shoot(Game.Turn.COMPUTER, 0, 9);
        assertEquals(Game.Turn.PLAYER, game.getTurn());
        repository.save(game, "Ana");
        SavedGame saved = repository.load().orElseThrow();

        FutureTask<Void> test = new FutureTask<>(() -> {
            LoadedView view = loadLoadedView(new DemoOpponent(), null);
            Parent root = view.root();
            Node boardPane = root.lookup("#boardPane");
            Node opponentPane = root.lookup("#opponentPane");
            Label phase = (Label) root.lookup("#phase");
            Label message = (Label) root.lookup("#message");
            assertTrue(boardPane.lookupAll("Line").isEmpty());

            view.controller().resumeGame(saved);
            root.applyCss();
            root.layout();

            assertEquals("Tu turno", phase.getText());
            assertTrue(message.getText().contains("Partida recuperada"));
            assertTrue(opponentPane.isVisible());
            assertFalse(opponentPane.isMouseTransparent());
            assertFalse(root.lookup("#inventory").isVisible());
            assertTrue(boardPane.isMouseTransparent());
            assertTrue(root.lookup("#startButton").isDisabled());
            // El tablero propio muestra el agua disparada por la máquina en (0, 9).
            assertEquals(2, boardPane.lookupAll("Line").size());
            // El tablero rival conserva el impacto en (0, 0) y el agua en (0, 9).
            assertEquals(2, opponentPane.lookupAll("Line").size());
            assertFalse(opponentPane.lookupAll("Circle").isEmpty());

            click(opponentPane, 0, 0);
            assertTrue(message.getText().contains("Ya disparaste"));
            click(opponentPane, 0, 1);
            assertEquals("Tu disparo en B1 · Tocado", message.getText());

            SavedGame updated = repository.load().orElseThrow();
            assertEquals("Ana", updated.nickname());
            assertEquals(Game.Turn.PLAYER, updated.game().getTurn());
            assertTrue(updated.game().getOpponentBoard().wasShot(0, 1));
            assertTrue(updated.game().getPlayerBoard().wasShot(0, 9));
            return null;
        });
        Platform.runLater(test);
        test.get(15, TimeUnit.SECONDS);
    }

    @Test
    void resumesComputerTurnAndExecutesPendingShot() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        Game game = newGame();
        game.shoot(Game.Turn.PLAYER, 0, 9);
        assertEquals(Game.Turn.COMPUTER, game.getTurn());
        repository.save(game, "Luis");
        SavedGame saved = repository.load().orElseThrow();

        CountDownLatch playerTurn = new CountDownLatch(1);
        AtomicReference<Parent> rootRef = new AtomicReference<>();
        OpponentStrategy strategy = new DemoOpponent() {
            @Override
            public Cell chooseTarget(Board target) {
                return new Cell(0, 9);
            }
        };
        FutureTask<Void> test = new FutureTask<>(() -> {
            LoadedView view = loadLoadedView(strategy, null);
            Parent root = view.root();
            rootRef.set(root);
            Label phase = (Label) root.lookup("#phase");
            Label computerMessage = (Label) root.lookup("#computerMessage");
            Node opponentPane = root.lookup("#opponentPane");
            phase.textProperty().addListener((observable, previous, current) -> {
                if ("Tu turno".equals(current)
                        && "Rival en J1 · Agua".equals(computerMessage.getText())) {
                    playerTurn.countDown();
                }
            });

            view.controller().resumeGame(saved);

            assertEquals("Turno de la máquina", phase.getText());
            assertTrue(opponentPane.isMouseTransparent());
            assertTrue(computerMessage.isVisible());
            return null;
        });
        Platform.runLater(test);
        test.get(10, TimeUnit.SECONDS);
        assertTrue(playerTurn.await(5, TimeUnit.SECONDS), "La máquina debe reanudar su disparo");

        SavedGame updated = repository.load().orElseThrow();
        assertEquals("Luis", updated.nickname());
        assertEquals(Game.Turn.PLAYER, updated.game().getTurn());
        assertTrue(updated.game().getOpponentBoard().wasShot(0, 9));
        assertTrue(updated.game().getPlayerBoard().wasShot(0, 9));
        assertEquals(0, updated.computerSunkShips());

        FutureTask<Void> uiCheck = new FutureTask<>(() -> {
            Parent root = rootRef.get();
            root.applyCss();
            root.layout();
            assertEquals("Tu turno", ((Label) root.lookup("#phase")).getText());
            assertEquals("Rival en J1 · Agua",
                    ((Label) root.lookup("#computerMessage")).getText());
            assertFalse(root.lookup("#opponentPane").isMouseTransparent());
            return null;
        });
        Platform.runLater(uiCheck);
        uiCheck.get(10, TimeUnit.SECONDS);
    }

    @Test
    void finishedSaveCannotBeResumed() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        Game game = newGame();
        for (Ship ship : game.getOpponentBoard().getFleet()) {
            for (int section = 0; section < ship.getType().length; section++) {
                game.shoot(Game.Turn.PLAYER, ship.row(section), ship.column(section));
            }
        }
        repository.save(game, "Marta");
        SavedGame finished = repository.load().orElseThrow();

        FutureTask<Void> test = new FutureTask<>(() -> {
            LoadedView view = loadLoadedView(new DemoOpponent(), null);
            Parent root = view.root();
            assertThrows(IllegalArgumentException.class, () -> view.controller().resumeGame(finished));
            assertFalse(root.lookup("#opponentPane").isVisible());
            assertTrue(root.lookup("#inventory").isVisible());
            assertTrue(root.lookup("#startButton").isDisabled());
            return null;
        });
        Platform.runLater(test);
        test.get(10, TimeUnit.SECONDS);
    }

    @Test
    void newGameDiscardsPreviousSaveAndUsesNewState() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        Game oldGame = newGame();
        oldGame.shoot(Game.Turn.PLAYER, 0, 9);
        oldGame.shoot(Game.Turn.COMPUTER, 0, 9);
        repository.save(oldGame, "Anterior");

        FutureTask<Void> test = new FutureTask<>(() -> {
            LoadedView view = loadLoadedView(new DemoOpponent(), null);
            Parent root = view.root();

            // Mismo orden que sigue Main al iniciar una partida nueva.
            new StartupService(repository).discardSavedGame();
            assertFalse(repository.hasSave());
            view.controller().setNickname("Nueva");
            placeFleet(root);
            ((Button) root.lookup("#startButton")).fire();
            Node opponent = root.lookup("#opponentPane");
            click(opponent, 0, 0);

            SavedGame saved = repository.load().orElseThrow();
            assertEquals("Nueva", saved.nickname());
            assertEquals(Game.Turn.PLAYER, saved.game().getTurn());
            assertTrue(saved.game().getOpponentBoard().wasShot(0, 0));
            assertFalse(saved.game().getOpponentBoard().wasShot(0, 9));
            assertFalse(saved.game().getPlayerBoard().wasShot(0, 9));
            assertEquals(0, saved.playerSunkShips());
            assertEquals(0, saved.computerSunkShips());
            return null;
        });
        Platform.runLater(test);
        test.get(15, TimeUnit.SECONDS);
    }

    @Test
    void restartCancelsPendingShotAndKeepsNickname() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        FutureTask<Void> test = new FutureTask<>(() -> {
            Parent root = loadView();
            placeFleet(root);
            ((Button) root.lookup("#startButton")).fire();
            click(root.lookup("#opponentPane"), 0, 9);
            assertEquals(Game.Turn.COMPUTER, repository.load().orElseThrow().game().getTurn());

            Parent next = restart(root);
            assertFalse(repository.hasSave());
            assertEquals("0 / 10 colocados", ((Label) next.lookup("#counter")).getText());
            assertTrue(next.lookup("#startButton").isDisabled());
            assertFalse(next.lookup("#opponentPane").isVisible());
            assertFalse(next.lookup("#previewButton").isDisabled());
            placeFleet(next);
            ((Button) next.lookup("#startButton")).fire();
            click(next.lookup("#opponentPane"), 0, 5);
            return null;
        });
        Platform.runLater(test);
        test.get(15, TimeUnit.SECONDS);
        // Espera más que el turno anterior para detectar si sobrescribe el nuevo guardado.
        Thread.sleep(1200);
        SavedGame saved = repository.load().orElseThrow();
        assertEquals("Prueba", saved.nickname());
        assertEquals(1, saved.playerSunkShips());
        assertFalse(saved.game().getOpponentBoard().wasShot(0, 9));
        assertFalse(saved.game().getPlayerBoard().wasShot(0, 0));
    }

    @Test
    void cancelNewGameResumesPendingTurn() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        CountDownLatch playerTurn = new CountDownLatch(1);
        FutureTask<Parent> request = new FutureTask<>(() -> {
            Parent root = loadView();
            placeFleet(root);
            ((Button) root.lookup("#startButton")).fire();
            click(root.lookup("#opponentPane"), 0, 9);
            ((Button) root.lookup("#newGameButton")).fire();
            assertTrue(root.lookup("#confirmation").isVisible());
            assertTrue(root.lookup("#boards").isDisabled());
            return root;
        });
        Platform.runLater(request);
        Parent root = request.get(15, TimeUnit.SECONDS);
        Thread.sleep(1200);
        assertEquals(Game.Turn.COMPUTER, repository.load().orElseThrow().game().getTurn());
        FutureTask<Void> cancel = new FutureTask<>(() -> {
            Label phase = (Label) root.lookup("#phase");
            phase.textProperty().addListener((obs, previous, current) -> {
                if (current.equals("Tu turno")) playerTurn.countDown();
            });
            ((Button) root.lookup("#cancelButton")).fire();
            assertFalse(root.lookup("#confirmation").isVisible());
            assertFalse(root.lookup("#boards").isDisabled());
            return null;
        });
        Platform.runLater(cancel);
        cancel.get(5, TimeUnit.SECONDS);
        assertTrue(playerTurn.await(5, TimeUnit.SECONDS));
        Game saved = repository.load().orElseThrow().game();
        assertTrue(saved.getOpponentBoard().wasShot(0, 9));
        assertTrue(saved.getPlayerBoard().wasShot(0, 0));
    }

    private Parent restart(Parent root) {
        Scene scene = root.getScene();
        ((Button) root.lookup("#newGameButton")).fire();
        ((Button) root.lookup("#confirmButton")).fire();
        Parent next = scene.getRoot();
        assertNotSame(root, next);
        next.applyCss();
        next.layout();
        return next;
    }

    private Game newGame() throws Exception {
        DemoOpponent strategy = new DemoOpponent();
        Board player = strategy.createBoard();
        Board opponent = strategy.createBoard();
        return new Game(player, opponent);
    }

    private void placeFleet(Parent root) {
        VBox shipList = (VBox) root.lookup("#shipList");
        Node board = root.lookup("#boardPane");
        // Una nave horizontal por fila, de mayor a menor.
        int row = 0;
        for (int type = 0; type < 4; type++) {
            for (int i = 0; i <= type; i++) {
                drag(shipList.getChildren().get(type), board, row++, 1);
                root.applyCss();
                root.layout();
            }
        }
    }

    private void drag(Node card, Node board, int row, int column) {
        Point2D destination = board.localToScene(44 + 36 * column, 44 + 36 * row);
        card.fireEvent(mouseEvent(MouseEvent.MOUSE_PRESSED, card.localToScene(10, 10)));
        card.fireEvent(mouseEvent(MouseEvent.MOUSE_DRAGGED, destination));
        card.fireEvent(mouseEvent(MouseEvent.MOUSE_RELEASED, destination));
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
