package co.edu.univalle.navalbattle.controller;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;
import co.edu.univalle.navalbattle.model.*;
import co.edu.univalle.navalbattle.view.ShipBuilder;
import co.edu.univalle.navalbattle.view.BoardView;
import javafx.fxml.FXML;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;

/** Conecta los eventos de la ventana con las reglas de colocación. */
public class PlacementController {
    /** FXMLLoader crea el controlador antes de inyectar los controles. */
    public PlacementController() {}

    @FXML private Pane boardPane;
    @FXML private VBox inventory, shipList;
    @FXML private Label phase, counter, detail, message;
    @FXML private Button startButton, clearBoard;
    @FXML private ToggleGroup orientation;
    @FXML private ToggleButton vertical;
    @FXML private ProgressBar progress;

    private Board board = new Board();
    private BoardView boardView;
    private ShipType selectedType;
    private Ship movingShip;
    private int rowOffset, columnOffset;

    /** Conecta los eventos del tablero con las acciones de colocación. */
    @FXML
    private void initialize() {
        boardView = new BoardView(boardPane);
        orientation.selectedToggleProperty().addListener((obs, previous, current) -> {
            if (current == null) orientation.selectToggle(previous);
        });
        boardPane.setOnMousePressed(this::pickUpShip);
        boardPane.setOnMouseMoved(this::preview);
        boardPane.setOnMouseExited(e -> boardView.clearPreview());
        boardPane.setOnMouseDragged(this::preview);
        boardPane.setOnMouseReleased(this::dropShip);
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

    /** La primera historia termina cuando la flota queda bloqueada. */
    @FXML
    private void startGame() {
        try {
            board.lockFleet();
            clearSelection();
            inventory.setDisable(true);
            boardPane.setMouseTransparent(true);
            startButton.setDisable(true);
            clearBoard.setDisable(true);
            phase.setText("FLOTA CONFIRMADA");
            detail.setText("10 barcos en posición");
            message.setText("Partida iniciada. La flota ya no se puede modificar.");
        } catch (InvalidPlacementException error) {
            message.setText(error.getMessage());
        }
    }
}
