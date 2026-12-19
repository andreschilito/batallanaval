package co.edu.univalle.navalbattle.persistence;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;
import co.edu.univalle.navalbattle.exception.PersistenceException;
import co.edu.univalle.navalbattle.model.Board;
import co.edu.univalle.navalbattle.model.DemoOpponent;
import co.edu.univalle.navalbattle.model.Game;
import co.edu.univalle.navalbattle.model.Ship;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Stream;

import static co.edu.univalle.navalbattle.model.Game.Turn.COMPUTER;
import static co.edu.univalle.navalbattle.model.Game.Turn.LOST;
import static co.edu.univalle.navalbattle.model.Game.Turn.PLAYER;
import static org.junit.jupiter.api.Assertions.*;

/** Guardado, recuperación y validación de partidas. */
class GameRepositoryTest {
    @TempDir
    Path directory;

    @Test
    void roundTripPreservesCompleteGameState() throws Exception {
        Game game = newGame();
        game.shoot(PLAYER, 0, 0);
        game.shoot(PLAYER, 0, 1);
        game.shoot(PLAYER, 0, 2);
        game.shoot(PLAYER, 0, 3);
        game.shoot(PLAYER, 0, 9);
        game.shoot(COMPUTER, 0, 0);
        game.shoot(COMPUTER, 0, 1);
        game.shoot(COMPUTER, 0, 2);
        game.shoot(COMPUTER, 0, 3);
        game.shoot(COMPUTER, 0, 9);
        assertEquals(PLAYER, game.getTurn());

        GameRepository repository = new GameRepository(directory);
        repository.save(game, "Ana");

        assertTrue(repository.hasSave());
        SavedGame saved = repository.load().orElseThrow();
        assertEquals("Ana", saved.nickname());
        assertEquals(1, saved.playerSunkShips());
        assertEquals(1, saved.computerSunkShips());
        assertFalse(saved.isFinished());
        assertEquals(PLAYER, saved.game().getTurn());
        assertNotSame(game, saved.game());

        assertBoardMatches(game.getPlayerBoard(), saved.game().getPlayerBoard());
        assertBoardMatches(game.getOpponentBoard(), saved.game().getOpponentBoard());
        assertShipReferences(saved.game().getPlayerBoard());
        assertShipReferences(saved.game().getOpponentBoard());
    }

    @Test
    void preservesComputerTurnAfterPlayerMiss() throws Exception {
        Game game = newGame();
        game.shoot(PLAYER, 0, 9);
        assertEquals(COMPUTER, game.getTurn());

        GameRepository repository = new GameRepository(directory);
        repository.save(game, "Luis");

        SavedGame saved = repository.load().orElseThrow();
        assertEquals(COMPUTER, saved.game().getTurn());
        assertTrue(saved.game().getOpponentBoard().wasShot(0, 9));
        assertFalse(saved.isFinished());
    }

    @Test
    void savesFinishedGameAsFinished() throws Exception {
        Game game = newGame();
        for (Ship ship : game.getOpponentBoard().getFleet()) {
            for (int section = 0; section < ship.getType().length; section++) {
                game.shoot(PLAYER, ship.row(section), ship.column(section));
            }
        }
        assertEquals(Game.Turn.WON, game.getTurn());

        GameRepository repository = new GameRepository(directory);
        repository.save(game, "Marta");

        Properties properties = readProperties();
        assertEquals("FINISHED", properties.getProperty("state"));
        assertEquals("10", properties.getProperty("playerSunkShips"));
        assertEquals("0", properties.getProperty("computerSunkShips"));

        SavedGame saved = repository.load().orElseThrow();
        assertTrue(saved.isFinished());
        assertEquals(Game.Turn.WON, saved.game().getTurn());
        assertEquals(10, saved.playerSunkShips());
    }

    @Test
    void savesLostGameAsFinished() throws Exception {
        Game game = newGame();
        game.shoot(PLAYER, 0, 9);
        assertEquals(COMPUTER, game.getTurn());
        for (Ship ship : game.getPlayerBoard().getFleet()) {
            for (int section = 0; section < ship.getType().length; section++) {
                game.shoot(COMPUTER, ship.row(section), ship.column(section));
            }
        }
        assertEquals(LOST, game.getTurn());

        GameRepository repository = new GameRepository(directory);
        repository.save(game, "Pedro");

        Properties properties = readProperties();
        assertEquals("FINISHED", properties.getProperty("state"));
        assertEquals("0", properties.getProperty("playerSunkShips"));
        assertEquals("10", properties.getProperty("computerSunkShips"));

        SavedGame saved = repository.load().orElseThrow();
        assertTrue(saved.isFinished());
        assertEquals(LOST, saved.game().getTurn());
        assertEquals(10, saved.computerSunkShips());
    }

    @Test
    void propertiesContainRequiredInformation() throws Exception {
        Game game = newGame();
        game.shoot(PLAYER, 0, 0);
        game.shoot(PLAYER, 0, 9);

        GameRepository repository = new GameRepository(directory);
        repository.save(game, "  Ana María  ");

        Properties properties = readProperties();
        assertEquals("Ana María", properties.getProperty("nickname"));
        assertEquals("0", properties.getProperty("playerSunkShips"));
        assertEquals("0", properties.getProperty("computerSunkShips"));
        assertEquals("ACTIVE", properties.getProperty("state"));
        assertTrue(Files.isRegularFile(directory.resolve(GameRepository.GAME_FILE_NAME)));
    }

    @Test
    void replacesSingleSaveAndDoesNotAccumulateFiles() throws Exception {
        Game game = newGame();
        GameRepository repository = new GameRepository(directory);
        repository.save(game, "Primera");
        repository.save(game, "Segunda");

        try (Stream<Path> files = Files.list(directory)) {
            assertEquals(2, files.count());
        }
        assertEquals("Segunda", repository.load().orElseThrow().nickname());
    }

    @Test
    void noSaveReturnsEmpty() throws Exception {
        GameRepository repository = new GameRepository(directory);
        assertFalse(repository.hasSave());
        assertEquals(Optional.empty(), repository.load());
    }

    @Test
    void corruptSerializedFileFails() throws Exception {
        GameRepository repository = new GameRepository(directory);
        repository.save(newGame(), "Ana");
        Files.write(directory.resolve(GameRepository.GAME_FILE_NAME), new byte[]{1, 2, 3});

        assertThrows(PersistenceException.class, repository::load);
    }

    @Test
    void incompleteSaveFails() throws Exception {
        GameRepository repository = new GameRepository(directory);
        repository.save(newGame(), "Ana");
        Files.delete(directory.resolve(GameRepository.PLAYER_FILE_NAME));

        assertFalse(repository.hasSave());
        assertThrows(PersistenceException.class, repository::load);
    }

    @Test
    void inconsistentSunkCountsFail() throws Exception {
        GameRepository repository = new GameRepository(directory);
        repository.save(newGame(), "Ana");
        Properties properties = readProperties();
        properties.setProperty("playerSunkShips", "9");
        writeProperties(properties);

        assertThrows(PersistenceException.class, repository::load);
    }

    @Test
    void inconsistentStateFails() throws Exception {
        GameRepository repository = new GameRepository(directory);
        repository.save(newGame(), "Ana");
        Properties properties = readProperties();
        properties.setProperty("state", "FINISHED");
        writeProperties(properties);

        assertThrows(PersistenceException.class, repository::load);
    }

    @Test
    void blankNicknameIsRejected() throws Exception {
        GameRepository repository = new GameRepository(directory);
        assertThrows(PersistenceException.class, () -> repository.save(newGame(), "   "));
        assertFalse(repository.hasSave());
    }

    @Test
    void deleteSaveRemovesBothFiles() throws Exception {
        GameRepository repository = new GameRepository(directory);
        repository.save(newGame(), "Ana");
        repository.deleteSave();

        assertFalse(repository.hasSave());
        assertEquals(Optional.empty(), repository.load());
    }

    private Game newGame() throws InvalidPlacementException {
        DemoOpponent strategy = new DemoOpponent();
        return new Game(strategy.createBoard(), strategy.createBoard());
    }

    private Properties readProperties() throws Exception {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(
                directory.resolve(GameRepository.PLAYER_FILE_NAME), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    private void writeProperties(Properties properties) throws Exception {
        try (java.io.Writer writer = Files.newBufferedWriter(
                directory.resolve(GameRepository.PLAYER_FILE_NAME), StandardCharsets.UTF_8)) {
            properties.store(writer, "Prueba");
        }
    }

    private void assertBoardMatches(Board expected, Board actual) {
        assertEquals(expected.isLocked(), actual.isLocked());
        assertEquals(expected.getFleet().size(), actual.getFleet().size());
        assertEquals(expected.sunkCount(), actual.sunkCount());
        for (int row = 0; row < Board.SIZE; row++) {
            for (int column = 0; column < Board.SIZE; column++) {
                assertEquals(expected.wasShot(row, column), actual.wasShot(row, column));
                Ship expectedShip = expected.shipAt(row, column);
                Ship actualShip = actual.shipAt(row, column);
                if (expectedShip == null) {
                    assertNull(actualShip);
                } else {
                    assertNotNull(actualShip);
                    assertEquals(expectedShip.getType(), actualShip.getType());
                    assertEquals(expectedShip.isSunk(), actualShip.isSunk());
                }
            }
        }
    }

    private void assertShipReferences(Board board) {
        for (Ship ship : board.getFleet()) {
            for (int section = 0; section < ship.getType().length; section++) {
                assertSame(ship, board.shipAt(ship.row(section), ship.column(section)));
            }
        }
    }
}
