package co.edu.univalle.navalbattle.view;

import co.edu.univalle.navalbattle.model.ShipType;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;

/** Construye el barco con un casco y una ventana por casilla. */
public class ShipBuilder {
    private final Group drawing = new Group();
    private final ShipType type;
    private final double cellSize;

    /**
     * Prepara el dibujo horizontal.
     * @param type tipo de barco
     * @param cellSize ancho de una casilla
     */
    public ShipBuilder(ShipType type, double cellSize) {
        this.type = type;
        this.cellSize = cellSize;
    }

    /**
     * Dibuja un casco de cinco puntos con la proa hacia la derecha.
     * @return constructor con el casco
     */
    public ShipBuilder hull() {
        double width = cellSize * type.length;
        double center = cellSize / 2;
        Polygon hull = new Polygon(
                3, center - 10,
                width - 12, center - 10,
                width - 3, center,
                width - 12, center + 10,
                3, center + 10
        );
        switch (type) {
            case AIRCRAFT_CARRIER -> hull.setFill(Color.DARKSLATEBLUE);
            case SUBMARINE -> hull.setFill(Color.TEAL);
            case DESTROYER -> hull.setFill(Color.SIENNA);
            case FRIGATE -> hull.setFill(Color.STEELBLUE);
        }
        drawing.getChildren().add(hull);
        return this;
    }

    /**
     * Coloca una ventana en el centro de cada casilla ocupada.
     * @return constructor con las ventanas
     */
    public ShipBuilder deck() {
        for (int i = 0; i < type.length; i++) {
            double x = i * cellSize + cellSize / 2;
            Circle window = new Circle(x, cellSize / 2, 4, Color.WHITE);
            drawing.getChildren().add(window);
        }
        return this;
    }

    /**
     * Agrupa las figuras para moverlas y girarlas juntas.
     * @return dibujo del barco
     */
    public Group build() {
        return drawing;
    }
}
