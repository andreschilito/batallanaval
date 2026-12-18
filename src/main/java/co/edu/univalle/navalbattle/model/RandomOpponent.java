package co.edu.univalle.navalbattle.model;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;
import java.util.Objects;
import java.util.Random;

/**
 * Estrategia de la máquina que coloca la flota de forma aleatoria.
 * En el siguiente paso también elegirá los disparos al azar.
 */
public class RandomOpponent {
    /** Intentos para ubicar un barco antes de descartar el tablero. */
    private static final int MAX_ATTEMPTS_PER_SHIP = 200;
    /** Tableros completos que se intentan antes de informar el fallo. */
    private static final int MAX_BOARD_ATTEMPTS = 100;

    private final Random random;

    /** Crea una estrategia con un generador aleatorio nuevo. */
    public RandomOpponent() {
        this(new Random());
    }

    /**
     * Permite usar un generador controlado desde pruebas del mismo paquete.
     * @param random generador que decidirá orientaciones y posiciones
     */
    RandomOpponent(Random random) {
        this.random = Objects.requireNonNull(random, "El generador aleatorio es obligatorio.");
    }

    /**
     * Genera una flota completa descartando los tableros que no se puedan completar.
     * @return tablero con los diez barcos
     * @throws InvalidPlacementException si se agotan los intentos generales
     */
    public Board createBoard() throws InvalidPlacementException {
        for (int attempt = 0; attempt < MAX_BOARD_ATTEMPTS; attempt++) {
            Board board = new Board();
            if (placeFleet(board)) return board;
        }
        throw new InvalidPlacementException("No se pudo generar una flota aleatoria válida.");
    }

    /**
     * Coloca toda la flota en un tablero vacío.
     * @param board tablero nuevo que se intenta completar
     * @return true si quedaron los diez barcos; false si conviene descartar el tablero
     * @throws InvalidPlacementException si una colocación válida es rechazada por el tablero
     */
    private boolean placeFleet(Board board) throws InvalidPlacementException {
        for (ShipType type : ShipType.values()) {
            for (int i = 0; i < type.quantity; i++) {
                if (!placeRandomShip(board, type)) return false;
            }
        }
        return board.isComplete();
    }

    /**
     * Intenta ubicar una nave en una casilla inicial y orientación aleatorias.
     * @param board tablero donde se está colocando la flota
     * @param type tipo de nave que se quiere colocar
     * @return true si se colocó; false si se agotaron los intentos para esta nave
     * @throws InvalidPlacementException si el tablero rechaza una posición ya validada
     */
    private boolean placeRandomShip(Board board, ShipType type) throws InvalidPlacementException {
        for (int attempt = 0; attempt < MAX_ATTEMPTS_PER_SHIP; attempt++) {
            boolean vertical = random.nextBoolean();
            int maxRow = vertical ? Board.SIZE - type.length : Board.SIZE - 1;
            int maxColumn = vertical ? Board.SIZE - 1 : Board.SIZE - type.length;
            int row = random.nextInt(maxRow + 1);
            int column = random.nextInt(maxColumn + 1);
            if (board.canPlace(type, row, column, vertical, null)) {
                board.placeShip(type, row, column, vertical, null);
                return true;
            }
        }
        return false;
    }
}
