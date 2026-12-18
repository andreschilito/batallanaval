package co.edu.univalle.navalbattle.model;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;
import org.junit.jupiter.api.Test;
import static co.edu.univalle.navalbattle.model.ShipType.*;
import static org.junit.jupiter.api.Assertions.*;

/** Comprueba las reglas de colocación y el bloqueo de la flota. */
class BoardTest {
    private final Board board = new Board();

    @Test
    void rejectsOutOfBoundsAndExtraShips() throws Exception {
        assertFalse(board.canPlace(AIRCRAFT_CARRIER, 0, 7, false, null));
        assertFalse(board.canPlace(AIRCRAFT_CARRIER, 7, 0, true, null));
        assertFalse(board.canPlace(FRIGATE, -1, 0, true, null));
        board.placeShip(AIRCRAFT_CARRIER, 6, 9, true, null);
        assertSame(board.shipAt(6,9), board.shipAt(9,9));
        assertThrows(InvalidPlacementException.class, () -> board.placeShip(AIRCRAFT_CARRIER,0,0,false,null));
    }

    @Test
    void keepsPreviousPositionAfterOverlap() throws Exception {
        board.placeShip(SUBMARINE,0,0,false,null);
        board.placeShip(FRIGATE,2,0,false,null);
        Ship sub = board.shipAt(0,0);
        assertThrows(InvalidPlacementException.class, () -> board.placeShip(SUBMARINE,0,0,true,sub));
        assertSame(sub, board.shipAt(0,2));
        assertEquals(FRIGATE, board.shipAt(2,0).getType());
        board.placeShip(SUBMARINE,0,1,true,sub);
        assertNull(board.shipAt(0,0));
        assertTrue(board.shipAt(2,1).isVertical());
        assertEquals(1, board.remaining(SUBMARINE));
    }

    @Test
    void locksOnlyCompleteFleets() throws InvalidPlacementException {
        assertThrows(InvalidPlacementException.class, board::lockFleet);
        assertFalse(board.isLocked());
        int row = 0;
        for (ShipType type : ShipType.values()) {
            for (int i = 0; i < type.quantity; i++) {
                board.placeShip(type, row++, 0, false, null);
            }
        }
        assertEquals(10, board.getFleet().size());
        board.lockFleet();
        Ship carrier = board.shipAt(0, 0);
        assertThrows(InvalidPlacementException.class,
                () -> board.placeShip(AIRCRAFT_CARRIER, 0, 1, false, carrier));
        assertSame(carrier, board.shipAt(0, 0));
    }
}
