package co.edu.univalle.navalbattle.model;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;
import co.edu.univalle.navalbattle.exception.InvalidShotException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static co.edu.univalle.navalbattle.model.Game.Turn.*;
import static co.edu.univalle.navalbattle.model.ShotResult.*;
import static org.junit.jupiter.api.Assertions.*;

/** Reglas de disparo y fin del combate. */
class GameTest {
    private final DemoOpponent strategy = new DemoOpponent();
    private Board player;
    private Board opponent;
    private Game game;

    @BeforeEach
    void prepare() throws InvalidPlacementException {
        player = strategy.createBoard();
        opponent = strategy.createBoard();
        game = new Game(player, opponent);
    }

    @Test
    void invalidShotsDoNotChangeTurnOrDamage() throws Exception {
        assertThrows(InvalidShotException.class, () -> game.shoot(COMPUTER, 0, 0));
        assertThrows(InvalidShotException.class, () -> game.shoot(PLAYER, -1, 0));
        assertEquals(HIT, game.shoot(PLAYER, 0, 0));
        assertThrows(InvalidShotException.class, () -> game.shoot(PLAYER, 0, 0));
        assertEquals(HIT, game.shoot(PLAYER, 0, 1));
        assertEquals(HIT, game.shoot(PLAYER, 0, 2));
        assertEquals(SUNK, game.shoot(PLAYER, 0, 3));
        assertTrue(opponent.shipAt(0, 0).isSunk());
        assertEquals(1, opponent.sunkCount());
        assertFalse(player.wasShot(0, 0));
        assertEquals(PLAYER, game.getTurn());
    }

    @Test
    void frigateSinksImmediatelyAndKeepsTurn() throws Exception {
        assertEquals(SUNK, game.shoot(PLAYER, 0, 5));
        assertEquals(PLAYER, game.getTurn());
        assertThrows(InvalidShotException.class, () -> game.shoot(PLAYER, 0, 5));
        assertEquals(1, opponent.sunkCount());
    }

    @Test
    void onlyMissPassesTurnAndCannotBeRepeated() throws Exception {
        assertEquals(MISS, game.shoot(PLAYER, 0, 9));
        assertTrue(opponent.wasShot(0, 9));
        assertThrows(InvalidShotException.class, () -> game.shoot(PLAYER, 0, 0));
        for (int column = 0; column < 4; column++) {
            OpponentStrategy.Cell target = strategy.chooseTarget(player);
            assertEquals(column, target.column());
            game.shoot(COMPUTER, target.row(), target.column());
            assertEquals(COMPUTER, game.getTurn());
        }
        assertEquals(1, player.sunkCount());
        assertEquals(MISS, game.shoot(COMPUTER, 0, 4));
        assertThrows(InvalidShotException.class, () -> game.shoot(PLAYER, 0, 9));
        assertEquals(PLAYER, game.getTurn());
    }

    @Test
    void lastHitWinsAndBlocksFurtherShots() throws Exception {
        sinkFleet(PLAYER, opponent);
        assertEquals(WON, game.getTurn());
        assertThrows(InvalidShotException.class, () -> game.shoot(PLAYER, 0, 9));
    }

    @Test
    void lastComputerHitEndsGame() throws Exception {
        game.shoot(PLAYER, 0, 9);
        sinkFleet(COMPUTER, player);
        assertEquals(LOST, game.getTurn());
        assertThrows(InvalidShotException.class, () -> game.shoot(COMPUTER, 0, 9));
    }

    private void sinkFleet(Game.Turn shooter, Board target) throws InvalidShotException {
        for (Ship ship : target.getFleet()) {
            for (int i = 0; i < ship.getType().length; i++) {
                game.shoot(shooter, ship.row(i), ship.column(i));
            }
        }
        assertEquals(10, target.sunkCount());
    }
}
