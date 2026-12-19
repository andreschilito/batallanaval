package co.edu.univalle.navalbattle.model;

import java.io.Serializable;

/** Un barco empieza en (fila, columna) y crece hacia abajo o a la derecha. */
public class Ship implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Modelo y longitud de la nave. */
    private final ShipType type;
    /** Fila inicial. */
    private final int row;
    /** Columna inicial. */
    private final int column;
    /** Dirección de las secciones. */
    private final boolean vertical;
    private int hits;

    Ship(ShipType type, int row, int column, boolean vertical) {
        this.type = type;
        this.row = row;
        this.column = column;
        this.vertical = vertical;
    }

    /**
     * Calcula la fila de una sección.
     * @param section índice dentro del barco, desde cero
     * @return fila de la sección indicada, contando desde cero
     */
    public int row(int section) {
        return vertical ? row + section : row;
    }

    /**
     * Calcula la columna de una sección.
     * @param section índice dentro del barco, desde cero
     * @return columna de la sección indicada, contando desde cero
     */
    public int column(int section) {
        return vertical ? column : column + section;
    }

    /**
     * Consulta el tipo de barco.
     * @return tipo de nave
     */
    public ShipType getType() { return type; }

    /**
     * Consulta la orientación.
     * @return si ocupa una columna
     */
    public boolean isVertical() { return vertical; }

    /** El tablero descarta disparos repetidos antes de contar un impacto. */
    void registerHit() { hits++; }

    /**
     * Comprueba si todas las secciones recibieron un impacto.
     * @return true cuando el barco se ha hundido
     */
    public boolean isSunk() { return hits == type.length; }
}
