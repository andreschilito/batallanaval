package co.edu.univalle.navalbattle.controller;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;
import co.edu.univalle.navalbattle.exception.InvalidShotException;
import co.edu.univalle.navalbattle.model.*;
import co.edu.univalle.navalbattle.view.ShipBuilder;
import co.edu.univalle.navalbattle.view.BoardView;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.util.Duration;
import java.util.Objects;

/** Conecta la colocación y los disparos con la ventana de juego. */
public class PlacementController {
    private final OpponentStrategy strategy;

    /** FXMLLoader crea el controlador antes de inyectar los controles. */
    public PlacementController() {
        this(new RandomOpponent());
    }

    /**
     * Permite usar una estrategia determinista desde las pruebas.
     * @param strategy estrategia que decidirá la flota y los disparos rivales
     */
    PlacementController(OpponentStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "La estrategia es obligatoria.");
    }

    @FXML private Pane boardPane, opponentPane;
    @FXML private HBox legend;
    @FXML private VBox inventory, shipList;
    @FXML private Label phase, counter, detail, message, rightTitle, computerMessage;
    @FXML private Button previewButton, startButton, clearBoard;
    @FXML private ToggleGroup orientation;
    @FXML private ToggleButton vertical;
    @FXML private ProgressBar progress;

    private Board board = new Board();
    private BoardView boardView;
    private ShipType selectedType;
    private Ship movingShip;
    private int rowOffset, columnOffset;

    private final PauseTransition delay = new PauseTransition(Duration.millis(900));
    private Board opponent;
    private BoardView opponentView;
    private Game game;

    /** Prepara una sola flota rival para la verificación y el combate. */
    @FXML
    private void initialize() throws InvalidPlacementException {
        boardView = new BoardView(boardPane);
        opponent = strategy.createBoard();
        opponentView = new BoardView(opponentPane);
        orientation.selectedToggleProperty().addListener((obs, previous, current) -> {
            if (current == null) orientation.selectToggle(previous);
        });
        boardPane.setOnMousePressed(this::pickUpShip);
        boardPane.setOnMouseMoved(this::preview);
        boardPane.setOnMouseExited(e -> boardView.clearPreview());
        boardPane.setOnMouseDragged(this::preview);
        boardPane.setOnMouseReleased(this::dropShip);
        delay.setOnFinished(event -> computerShot());
        refreshFleet();
    }

    /** Sincroniza el inventario, las figuras y el botón de inicio. */
    private void refreshFleet() {
        boardView.render(board);
        int total = board.getFleet().size();
        counter.setText(total + " / 10 colocados");
        progress.setProgress(total / 10.0);
        startButton.setDisable(!board.isComplete());
        clearBoard.setDisable(total == 0);
        shipList.getChildren().clear();
        for (ShipType type : ShipType.values()) {
            shipList.getChildren().add(createCard(type, board.remaining(type)));
        }
    }

    private HBox createCard(ShipType type, int quantity) {
        Label displayName = new Label(type.displayName);
        displayName.getStyleClass().add("ship-name");
        Label sizeLabel = new Label(type.length == 1 ? "1 casilla" : type.length + " casillas");
        sizeLabel.getStyleClass().add("hint");
        Label remainingCount = new Label("×" + quantity);
        remainingCount.getStyleClass().add("quantity");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox card = new HBox(16, new VBox(displayName, sizeLabel), spacer,
                new ShipBuilder(type, BoardView.CELL_SIZE).hull().deck().build(), remainingCount);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("card");
        card.setDisable(quantity == 0);
        card.setOnMousePressed(e -> {
            clearSelection();
            selectedType = type;
            card.getStyleClass().add("selected-card");
            message.setText(type.displayName + " seleccionado. Elige la casilla inicial.");
        });
        card.setOnMouseDragged(this::preview);
        card.setOnMouseReleased(e -> {
            if (!e.isStillSincePress()) dropShip(e);
        });
        return card;
    }

    private void clearSelection() {
        selectedType = null;
        movingShip = null;
        rowOffset = 0;
        columnOffset = 0;
        boardView.clearPreview();
        for (Node card : shipList.getChildren()) card.getStyleClass().remove("selected-card");
    }

    // Si se agarra el barco por el centro, esa misma sección sigue al ratón.
    private void pickUpShip(MouseEvent event) {
        if (board.isLocked() || selectedType != null) return;
        Point2D point = boardView.cellAt(event.getSceneX(), event.getSceneY());
        int cellRow = (int) point.getY();
        int cellColumn = (int) point.getX();
        if (!Board.isInside(cellRow, cellColumn)) return;
        movingShip = board.shipAt(cellRow, cellColumn);
        if (movingShip == null) return;
        selectedType = movingShip.getType();
        int section = cellRow - movingShip.row(0) + cellColumn - movingShip.column(0);
        if (vertical.isSelected()) rowOffset = section;
        else columnOffset = section;
    }

    private Point2D destination(MouseEvent event) {
        return boardView.cellAt(event.getSceneX(), event.getSceneY()).subtract(columnOffset, rowOffset);
    }

    private void preview(MouseEvent event) {
        if (selectedType == null) return;
        Point2D point = destination(event);
        int cellRow = (int) point.getY();
        int cellColumn = (int) point.getX();
        boolean valid = board.canPlace(selectedType, cellRow, cellColumn, vertical.isSelected(), movingShip);
        boardView.preview(cellRow, cellColumn, selectedType, vertical.isSelected(), valid);
    }

    /** Confirma el movimiento y limpia la selección aunque sea inválido. */
    private void dropShip(MouseEvent event) {
        if (selectedType == null || board.isLocked()) return;
        Point2D point = destination(event);
        try {
            board.placeShip(selectedType, (int) point.getY(), (int) point.getX(),
                    vertical.isSelected(), movingShip);
            message.setText(board.isComplete() ? "Flota lista. Ya puedes iniciar la partida."
                    : selectedType.displayName + " en posición. Puedes arrastrarlo para moverlo.");
        } catch (InvalidPlacementException error) {
            message.setText(error.getMessage());
        }
        clearSelection();
        refreshFleet();
    }

    @FXML
    private void resetBoard() {
        if (board.isLocked()) return;
        clearSelection();
        board = new Board();
        refreshFleet();
        message.setText("Tablero vacío. Vuelve a colocar tus barcos.");
    }

    /** Alterna el inventario con la flota rival de solo lectura antes de jugar. */
    @FXML
    private void toggleOpponentPreview() {
        if (game != null) return;

        clearSelection();
        boolean preview = !opponentPane.isVisible();
        show(inventory, !preview);
        show(opponentPane, preview);
        boardPane.setMouseTransparent(preview);
        opponentPane.setMouseTransparent(preview);
        clearBoard.setDisable(preview || board.getFleet().isEmpty());

        if (preview) {
            opponentView.render(opponent);
            previewButton.setText("Volver a mi flota");
            rightTitle.setText("Flota rival");
            detail.setText(opponent.getFleet().size() + " barcos");
            message.setText("Verificación del profesor. Al iniciar se ocultará la flota rival.");
        } else {
            previewButton.setText("Ver flota rival");
            rightTitle.setText("Tu flota");
            detail.setText("Por colocar");
            message.setText(board.isComplete() ? "Flota lista. Ya puedes iniciar la partida."
                    : "Continúa colocando tus barcos.");
        }
    }

    /** Cierra la verificación y muestra únicamente los disparos del jugador. */
    @FXML
    private void startGame() {
        try {
            game = new Game(board, opponent);
            clearSelection();
            inventory.setDisable(true);
            boardPane.setMouseTransparent(true);
            startButton.setDisable(true);
            previewButton.setDisable(true);
            clearBoard.setDisable(true);
            show(inventory, false);
            show(previewButton, false);
            show(startButton, false);
            show(clearBoard, false);
            show(progress, false);
            show(legend, true);
            show(computerMessage, true);
            show(opponentPane, true);
            rightTitle.setText("Tablero rival");
            message.setText("Elige una casilla del tablero rival.");
            refreshBattle();
        } catch (InvalidPlacementException error) {
            message.setText(error.getMessage());
        }
    }

    private void show(Node node, boolean visible) {
        node.setManaged(visible);
        node.setVisible(visible);
    }

    /** Ignora los encabezados y los clics fuera del turno humano. */
    @FXML
    private void fireShot(MouseEvent event) {
        if (game == null || game.getTurn() != Game.Turn.PLAYER) return;
        Point2D point = opponentView.cellAt(event.getSceneX(), event.getSceneY());
        int row = (int) point.getY();
        int column = (int) point.getX();
        if (!Board.isInside(row, column)) return;
        try {
            ShotResult result = game.shoot(Game.Turn.PLAYER, row, column);
            message.setText("Tu disparo en " + coordinate(row, column) + " · " + result.displayName);
            refreshBattle();
        } catch (InvalidShotException error) {
            message.setText(error.getMessage());
        }
    }

    private void computerShot() {
        OpponentStrategy.Cell cell = strategy.chooseTarget(board);
        try {
            ShotResult result = game.shoot(Game.Turn.COMPUTER, cell.row(), cell.column());
            computerMessage.setText("Rival en " + coordinate(cell.row(), cell.column()) + " · " + result.displayName);
            refreshBattle();
        } catch (InvalidShotException error) {
            computerMessage.setText(error.getMessage());
        }
    }

    private String coordinate(int row, int column) {
        return String.valueOf((char) ('A' + column)) + (row + 1);
    }

    /** Tras un acierto de la máquina se programa su siguiente tiro sin bloquear JavaFX. */
    private void refreshBattle() {
        boardView.render(board);
        opponentView.renderOpponent(opponent);
        counter.setText((board.getFleet().size() - board.sunkCount()) + " a flote");
        detail.setText(opponent.sunkCount() + " / " + opponent.getFleet().size() + " hundidos");
        opponentPane.setMouseTransparent(game.getTurn() != Game.Turn.PLAYER);
        switch (game.getTurn()) {
            case PLAYER -> phase.setText("Tu turno");
            case COMPUTER -> {
                phase.setText("Turno de la máquina");
                delay.playFromStart();
            }
            case WON -> phase.setText("¡Ganaste! Hundiste toda la flota rival.");
            case LOST -> phase.setText("Fin de la partida. Ganó la máquina.");
        }
    }
}
