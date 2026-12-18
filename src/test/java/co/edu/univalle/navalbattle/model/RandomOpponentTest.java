package co.edu.univalle.navalbattle.model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Reglas de colocación y disparo de la estrategia aleatoria. */
class RandomOpponentTest {
    @Test
    void createsCompleteValidFleetWithoutOverlaps() throws Exception {
        RandomOpponent opponent = new RandomOpponent(new Random(2026L));
        for (int sample = 0; sample < 200; sample++) {
            Board board = opponent.createBoard();
            assertTrue(board.isComplete());
            assertFalse(board.isLocked());
            assertEquals(10, board.getFleet().size());
            for (ShipType type : ShipType.values()) {
                int count = 0;
                for (Ship ship : board.getFleet()) {
                    if (ship.getType() == type) count++;
                }
                assertEquals(type.quantity, count);
            }

            boolean[][] occupied = new boolean[Board.SIZE][Board.SIZE];
            for (Ship ship : board.getFleet()) {
                for (int section = 0; section < ship.getType().length; section++) {
                    int row = ship.row(section);
                    int column = ship.column(section);
                    assertTrue(Board.isInside(row, column));
                    assertSame(ship, board.shipAt(row, column));
                    assertFalse(occupied[row][column], "Dos barcos ocupan la misma casilla.");
                    occupied[row][column] = true;
                }
            }
        }
    }

    @Test
    void generatesDifferentLayouts() throws Exception {
        RandomOpponent opponent = new RandomOpponent(new Random(2026L));
        Set<String> layouts = new HashSet<>();
        for (int sample = 0; sample < 50; sample++) {
            layouts.add(signature(opponent.createBoard()));
        }
        assertTrue(layouts.size() > 1, "El generador debe producir ubicaciones distintas.");
    }

    @Test
    void choosesOnlyUnshotCellsAndNeverRepeats() throws Exception {
        RandomOpponent opponent = new RandomOpponent(new Random(7L));
        Board board = opponent.createBoard();
        board.lockFleet();

        boolean[][] chosen = new boolean[Board.SIZE][Board.SIZE];
        for (int shot = 0; shot < Board.SIZE * Board.SIZE; shot++) {
            OpponentStrategy.Cell cell = opponent.chooseTarget(board);
            assertTrue(Board.isInside(cell.row(), cell.column()));
            assertFalse(board.wasShot(cell.row(), cell.column()));
            assertFalse(chosen[cell.row()][cell.column()]);
            chosen[cell.row()][cell.column()] = true;
            board.receiveShot(cell.row(), cell.column());
        }

        assertThrows(IllegalStateException.class, () -> opponent.chooseTarget(board));
    }

    @Test
    void randomGameEndsRespectingTurnRules() throws Exception {
        RandomOpponent chooser = new RandomOpponent(new Random(99L));
        Board player = new RandomOpponent(new Random(1L)).createBoard();
        Board opponent = new RandomOpponent(new Random(2L)).createBoard();
        Game game = new Game(player, opponent);

        int shots = 0;
        int maxShots = Board.SIZE * Board.SIZE * 2;
        while (game.getTurn() == Game.Turn.PLAYER || game.getTurn() == Game.Turn.COMPUTER) {
            assertTrue(shots < maxShots, "La partida debe terminar antes de agotar los tableros.");
            Board target = game.getTurn() == Game.Turn.PLAYER ? opponent : player;
            OpponentStrategy.Cell cell = chooser.chooseTarget(target);
            assertFalse(target.wasShot(cell.row(), cell.column()));
            game.shoot(game.getTurn(), cell.row(), cell.column());
            shots++;
        }

        assertTrue(game.getTurn() == Game.Turn.WON || game.getTurn() == Game.Turn.LOST);
        assertEquals(10, game.getTurn() == Game.Turn.WON ? opponent.sunkCount() : player.sunkCount());
    }

    private String signature(Board board) {
        StringBuilder text = new StringBuilder();
        for (Ship ship : board.getFleet()) {
            text.append(ship.getType().ordinal()).append('@')
                    .append(ship.row(0)).append(',').append(ship.column(0)).append(',')
                    .append(ship.isVertical() ? 'V' : 'H').append(';');
        }
        return text.toString();
    }
}
