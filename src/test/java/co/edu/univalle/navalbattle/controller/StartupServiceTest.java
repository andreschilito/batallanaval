package co.edu.univalle.navalbattle.controller;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;
import co.edu.univalle.navalbattle.model.Board;
import co.edu.univalle.navalbattle.model.DemoOpponent;
import co.edu.univalle.navalbattle.model.Game;
import co.edu.univalle.navalbattle.model.Ship;
import co.edu.univalle.navalbattle.persistence.GameRepository;
import co.edu.univalle.navalbattle.persistence.SavedGame;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de la decisión de arranque, sin diálogos ni ventana JavaFX. */
class StartupServiceTest {
    @TempDir
    Path saveDirectory;

    @Test
    void noSaveStartsNewGame() throws Exception {
        StartupService service = new StartupService(new GameRepository(saveDirectory));

        StartupService.Status status = service.inspect();

        assertEquals(StartupService.State.NO_SAVE, status.state());
        assertNull(status.savedGame());
        assertFalse(status.message().isBlank());
    }

    @Test
    void activeSaveOffersContinuationWithCompleteState() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        Game game = newGame();
        game.shoot(Game.Turn.PLAYER, 0, 0);
        game.shoot(Game.Turn.PLAYER, 0, 9);
        game.shoot(Game.Turn.COMPUTER, 0, 9);
        assertEquals(Game.Turn.PLAYER, game.getTurn());
        repository.save(game, "Ana");
        StartupService service = new StartupService(repository);

        StartupService.Status status = service.inspect();

        assertEquals(StartupService.State.ACTIVE, status.state());
        assertNotNull(status.savedGame());
        assertEquals("Ana", status.savedGame().nickname());
        assertEquals(Game.Turn.PLAYER, status.savedGame().game().getTurn());
        assertTrue(status.savedGame().game().getOpponentBoard().wasShot(0, 0));
        assertTrue(status.savedGame().game().getPlayerBoard().wasShot(0, 9));
        assertEquals(0, status.savedGame().playerSunkShips());
        assertEquals(0, status.savedGame().computerSunkShips());
    }

    @Test
    void finishedWonSaveIsDetectedAndNotActive() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        Game game = newGame();
        for (Ship ship : game.getOpponentBoard().getFleet()) {
            for (int section = 0; section < ship.getType().length; section++) {
                game.shoot(Game.Turn.PLAYER, ship.row(section), ship.column(section));
            }
        }
        repository.save(game, "Marta");
        StartupService service = new StartupService(repository);

        StartupService.Status status = service.inspect();

        assertEquals(StartupService.State.FINISHED, status.state());
        assertTrue(status.savedGame().isFinished());
        assertEquals(Game.Turn.WON, status.savedGame().game().getTurn());
        assertTrue(status.message().contains("terminó"));
        assertTrue(status.message().contains("ganaste"));
    }

    @Test
    void finishedLostSaveIsDetected() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        Game game = newGame();
        game.shoot(Game.Turn.PLAYER, 0, 9);
        for (Ship ship : game.getPlayerBoard().getFleet()) {
            for (int section = 0; section < ship.getType().length; section++) {
                game.shoot(Game.Turn.COMPUTER, ship.row(section), ship.column(section));
            }
        }
        repository.save(game, "Pedro");
        StartupService service = new StartupService(repository);

        StartupService.Status status = service.inspect();

        assertEquals(StartupService.State.FINISHED, status.state());
        assertEquals(Game.Turn.LOST, status.savedGame().game().getTurn());
        assertTrue(status.message().contains("perdiste"));
    }

    @Test
    void corruptSerializedFileReportsReadableError() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        repository.save(newGame(), "Ana");
        Files.write(saveDirectory.resolve(GameRepository.GAME_FILE_NAME), new byte[]{1, 2, 3});
        StartupService service = new StartupService(repository);

        StartupService.Status status = service.inspect();

        assertEquals(StartupService.State.CORRUPT, status.state());
        assertNull(status.savedGame());
        assertTrue(status.message().contains("No se pudo recuperar la partida guardada"));
    }

    @Test
    void incompleteSaveReportsReadableError() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        repository.save(newGame(), "Ana");
        Files.delete(saveDirectory.resolve(GameRepository.PLAYER_FILE_NAME));
        StartupService service = new StartupService(repository);

        StartupService.Status status = service.inspect();

        assertEquals(StartupService.State.CORRUPT, status.state());
        assertNull(status.savedGame());
        assertTrue(status.message().contains("incompleto"));
    }

    @Test
    void inconsistentPropertiesReportCorruptSave() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        repository.save(newGame(), "Ana");
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(
                saveDirectory.resolve(GameRepository.PLAYER_FILE_NAME), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        properties.setProperty("state", "FINISHED");
        try (java.io.Writer writer = Files.newBufferedWriter(
                saveDirectory.resolve(GameRepository.PLAYER_FILE_NAME), StandardCharsets.UTF_8)) {
            properties.store(writer, "Prueba");
        }
        StartupService service = new StartupService(repository);

        StartupService.Status status = service.inspect();

        assertEquals(StartupService.State.CORRUPT, status.state());
        assertNull(status.savedGame());
        assertFalse(status.message().isBlank());
    }

    @Test
    void discardSavedGameRemovesPreviousGameBeforeNewOne() throws Exception {
        GameRepository repository = new GameRepository(saveDirectory);
        repository.save(newGame(), "Anterior");
        StartupService service = new StartupService(repository);
        assertEquals(StartupService.State.ACTIVE, service.inspect().state());

        service.discardSavedGame();

        assertEquals(StartupService.State.NO_SAVE, service.inspect().state());
        assertFalse(repository.hasSave());

        Game newGame = newGame();
        newGame.shoot(Game.Turn.PLAYER, 0, 0);
        repository.save(newGame, "Nueva");
        StartupService.Status status = service.inspect();
        assertEquals(StartupService.State.ACTIVE, status.state());
        assertEquals("Nueva", status.savedGame().nickname());
        assertTrue(status.savedGame().game().getOpponentBoard().wasShot(0, 0));
    }

    @Test
    void discardWithoutSaveIsHarmless() throws Exception {
        StartupService service = new StartupService(new GameRepository(saveDirectory));

        assertDoesNotThrow(service::discardSavedGame);
        assertEquals(StartupService.State.NO_SAVE, service.inspect().state());
    }

    private Game newGame() throws InvalidPlacementException {
        DemoOpponent strategy = new DemoOpponent();
        Board player = strategy.createBoard();
        Board opponent = strategy.createBoard();
        return new Game(player, opponent);
    }
}
