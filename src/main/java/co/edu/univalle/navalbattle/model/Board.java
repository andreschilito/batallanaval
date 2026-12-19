package co.edu.univalle.navalbattle.model;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;
import co.edu.univalle.navalbattle.exception.InvalidShotException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Las casillas de una nave comparten una misma referencia a Ship. */
public class Board implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Crea un tablero sin barcos. */
    public Board() {}

    /** Número de filas y columnas. */
    public static final int SIZE = 10;
    /** Cada posición apunta a su barco o queda vacía. */
    private final Ship[][] cells = new Ship[SIZE][SIZE];
    private final boolean[][] shots = new boolean[SIZE][SIZE];
    /** Una entrada por nave, sin duplicar sus secciones. */
    private final List<Ship> fleet = new ArrayList<>();
    /** Impide editar la flota una vez confirmada. */
    private boolean locked;

    /**
     * Consulta la flota colocada.
     * @return barcos colocados, en una lista de solo lectura
     */
    public List<Ship> getFleet() { return List.copyOf(fleet); }

    /**
     * Busca una nave por coordenadas.
     * @param row fila de 0 a 9
     * @param column columna de 0 a 9
     * @return barco de la casilla o null si es agua
     */
    public Ship shipAt(int row, int column) {
        return cells[row][column];
    }

    /**
     * Descuenta las unidades que ya están en el tablero.
     * @param type clase de nave
     * @return unidades del tipo indicado que faltan por colocar
     */
    public int remaining(ShipType type) {
        int remainingCount = type.quantity;
        for (Ship ship : fleet) {
            if (ship.getType() == type) remainingCount--;
        }
        return remainingCount;
    }

    /**
     * Comprueba la composición de la flota.
     * @return si están todas las unidades reglamentarias
     */
    public boolean isComplete() {
        for (ShipType type : ShipType.values()) {
            if (remaining(type) != 0) return false;
        }
        return true;
    }

    /**
     * Valida los dos índices de la matriz.
     * @param row fila de 0 a 9
     * @param column columna de 0 a 9
     * @return si las coordenadas pertenecen al tablero
     */
    public static boolean isInside(int row, int column) {
        return row >= 0 && row < SIZE && column >= 0 && column < SIZE;
    }

    /**
     * Valida la vista previa sin alterar la flota. Se permite pisar la posición anterior.
     * @param type clase de nave
     * @param row fila de 0 a 9
     * @param column columna de 0 a 9
     * @param vertical true para avanzar hacia abajo y false para avanzar a la derecha
     * @param previous nave que se mueve, o null para una nueva
     * @return true si todas las secciones tienen espacio y la nave está disponible
     */
    public boolean canPlace(ShipType type, int row, int column, boolean vertical, Ship previous) {
        if (locked) return false;
        if (previous == null && remaining(type) == 0) return false;
        if (previous != null && (!fleet.contains(previous) || previous.getType() != type)) return false;

        Ship candidate = new Ship(type, row, column, vertical);
        for (int i = 0; i < type.length; i++) {
            int cellRow = candidate.row(i);
            int cellColumn = candidate.column(i);
            if (!isInside(cellRow, cellColumn)) return false;
            if (cells[cellRow][cellColumn] != null && cells[cellRow][cellColumn] != previous) return false;
        }
        return true;
    }

    /**
     * Coloca una nave o reemplaza una existente solo si la nueva posición es válida.
     * @param previous nave que se mueve, o null al sacar una del inventario
     * @param type clase de nave
     * @param row fila de 0 a 9
     * @param column columna de 0 a 9
     * @param vertical true para avanzar hacia abajo y false para avanzar a la derecha
     * @throws InvalidPlacementException si la ubicación o el inventario no lo permiten
     */
    public void placeShip(ShipType type, int row, int column, boolean vertical, Ship previous)
            throws InvalidPlacementException {
        if (locked) throw new InvalidPlacementException("La flota ya está confirmada.");
        if (!canPlace(type, row, column, vertical, previous)) {
            throw new InvalidPlacementException("Busca espacio libre dentro del tablero.");
        }
        if (previous != null) {
            fleet.remove(previous);
            for (int i = 0; i < type.length; i++) {
                cells[previous.row(i)][previous.column(i)] = null;
            }
        }
        Ship candidate = new Ship(type, row, column, vertical);
        fleet.add(candidate);
        for (int i = 0; i < type.length; i++) {
            cells[candidate.row(i)][candidate.column(i)] = candidate;
        }
    }

    /**
     * Confirma la distribución e impide cambios al comenzar la partida.
     * @throws InvalidPlacementException si aún quedan barcos por colocar
     */
    public void lockFleet() throws InvalidPlacementException {
        if (!isComplete()) throw new InvalidPlacementException("Coloca los diez barcos antes de iniciar.");
        locked = true;
    }

    /**
     * Indica si terminó la preparación.
     * @return true si ya se confirmó la flota
     */
    public boolean isLocked() { return locked; }

    /**
     * Consulta los disparos recibidos, incluidos los que cayeron al agua.
     * @param row fila de 0 a 9
     * @param column columna de 0 a 9
     * @return true si la casilla ya se usó
     */
    public boolean wasShot(int row, int column) {
        return shots[row][column];
    }

    /** Registra una sola vez el disparo autorizado por la partida. */
    ShotResult receiveShot(int row, int column) throws InvalidShotException {
        if (!locked) throw new IllegalStateException("Primero confirma la flota.");
        if (!isInside(row, column)) throw new InvalidShotException("Elige una casilla dentro del tablero.");
        if (shots[row][column]) throw new InvalidShotException("Ya disparaste allí. Elige otra casilla.");

        shots[row][column] = true;
        Ship ship = cells[row][column];
        if (ship == null) return ShotResult.MISS;
        ship.registerHit();
        return ship.isSunk() ? ShotResult.SUNK : ShotResult.HIT;
    }

    /**
     * Cuenta las bajas de esta flota.
     * @return número de barcos hundidos
     */
    public int sunkCount() {
        int count = 0;
        for (Ship ship : fleet) {
            if (ship.isSunk()) count++;
        }
        return count;
    }
}
