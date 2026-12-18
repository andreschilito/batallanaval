package co.edu.univalle.navalbattle.view;

import co.edu.univalle.navalbattle.model.*;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Rotate;

/** Dibuja la cuadrícula y traduce entre coordenadas del ratón y casillas. */
public class BoardView {
    /** Ancho y alto de una casilla en píxeles. */
    public static final int CELL_SIZE = 36;
    private static final int MARGIN = 26;
    private final Pane panel;
    private final Group ships = new Group();
    private final Group previewLayer = new Group();

    /**
     * Crea la cuadrícula una sola vez y superpone dos capas transparentes al ratón.
     * @param panel contenedor de la vista en FXML
     */
    public BoardView(Pane panel) {
        this.panel = panel;
        panel.setPrefSize(386, 386);
        panel.setMaxSize(386, 386);
        panel.setMinSize(386, 386);
        for (int i = 0; i < Board.SIZE; i++) {
            label(String.valueOf((char) ('A' + i)), offset(i), 0, CELL_SIZE, MARGIN);
            label(String.valueOf(i+1), 0, offset(i), MARGIN, CELL_SIZE);
            for (int j = 0; j < Board.SIZE; j++) {
                Rectangle cell = square(i, j, "#d6efff");
                cell.setStroke(Color.web("#86b4d0"));
                cell.getStyleClass().add("cell");
                panel.getChildren().add(cell);
            }
        }
        ships.setMouseTransparent(true);
        previewLayer.setMouseTransparent(true);
        panel.getChildren().addAll(ships, previewLayer);
    }

    private void label(String text, int x, int y, int width, int height) {
        Label header = new Label(text);
        header.getStyleClass().add("axis");
        header.setAlignment(Pos.CENTER);
        header.setPrefSize(width, height);
        header.relocate(x, y);
        panel.getChildren().add(header);
    }

    private int offset(int index) { return MARGIN + index * CELL_SIZE; }

    private Rectangle square(int row, int column, String color) {
        Rectangle square = new Rectangle(offset(column), offset(row), CELL_SIZE, CELL_SIZE);
        square.setFill(Color.web(color));
        return square;
    }

    /**
     * Convierte la posición del ratón en índices de la cuadrícula.
     * @param x coordenada horizontal de la escena
     * @param y coordenada vertical de la escena
     * @return punto con x = columna, y = fila, también fuera de la cuadrícula
     */
    public Point2D cellAt(double x, double y) {
        Point2D local = panel.sceneToLocal(x, y);
        return new Point2D(Math.floor((local.getX()-MARGIN)/CELL_SIZE), Math.floor((local.getY()-MARGIN)/CELL_SIZE));
    }

    /**
     * Quita la previsualización de colocación.
     */
    public void clearPreview() { previewLayer.getChildren().clear(); }

    /**
     * Resalta en verde o rojo las casillas que ocuparía el barco.
     * @param row fila de 0 a 9
     * @param column columna de 0 a 9
     * @param type clase de nave
     * @param vertical true para avanzar hacia abajo y false para avanzar a la derecha
     * @param valid indica si la colocación está permitida
     */
    public void preview(int row, int column, ShipType type, boolean vertical, boolean valid) {
        clearPreview();
        for (int i = 0; i < type.length; i++) {
            int cellRow = vertical ? row+i : row;
            int cellColumn = vertical ? column : column+i;
            if (Board.isInside(cellRow, cellColumn)) {
                String color = valid ? "#41bb6588" : "#ef444488";
                previewLayer.getChildren().add(square(cellRow, cellColumn, color));
            }
        }
    }

    /**
     * Dibuja la flota en su posición actual.
     * @param board tablero que se mostrará completo
     */
    public void render(Board board) {
        ships.getChildren().clear();
        for (Ship ship : board.getFleet()) drawShip(ship);
    }

    private void drawShip(Ship ship) {
        Group drawing = new ShipBuilder(ship.getType(), CELL_SIZE).hull().deck().build();
        if (ship.isVertical()) drawing.getTransforms().add(new Rotate(90, CELL_SIZE/2, CELL_SIZE/2));
        drawing.setLayoutX(offset(ship.column(0)));
        drawing.setLayoutY(offset(ship.row(0)));
        ships.getChildren().add(drawing);
    }
}
