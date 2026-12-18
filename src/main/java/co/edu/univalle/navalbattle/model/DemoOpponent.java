package co.edu.univalle.navalbattle.model;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;
import static co.edu.univalle.navalbattle.model.ShipType.*;

/** Rival de prueba con posiciones fijas y disparos por filas. */
public class DemoOpponent implements OpponentStrategy {
    /** Crea un rival con decisiones reproducibles. */
    public DemoOpponent() {}

    @Override
    public Board createBoard() throws InvalidPlacementException {
        Board board = new Board();
        board.placeShip(AIRCRAFT_CARRIER, 0, 0, false, null);
        board.placeShip(SUBMARINE, 2, 1, true, null);
        board.placeShip(SUBMARINE, 7, 4, false, null);
        board.placeShip(DESTROYER, 1, 8, true, null);
        board.placeShip(DESTROYER, 4, 4, false, null);
        board.placeShip(DESTROYER, 8, 0, false, null);
        board.placeShip(FRIGATE, 0, 5, false, null);
        board.placeShip(FRIGATE, 5, 8, false, null);
        board.placeShip(FRIGATE, 6, 2, false, null);
        board.placeShip(FRIGATE, 9, 9, false, null);
        return board;
    }

    @Override
    public Cell chooseTarget(Board target) {
        for (int row = 0; row < Board.SIZE; row++) {
            for (int column = 0; column < Board.SIZE; column++) {
                if (!target.wasShot(row, column)) return new Cell(row, column);
            }
        }
        throw new IllegalStateException("No quedan casillas disponibles.");
    }
}
