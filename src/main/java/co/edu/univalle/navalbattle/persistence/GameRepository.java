package co.edu.univalle.navalbattle.persistence;

import co.edu.univalle.navalbattle.exception.PersistenceException;
import co.edu.univalle.navalbattle.model.Board;
import co.edu.univalle.navalbattle.model.Game;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

/**
 * Guarda y recupera una única partida mediante un archivo serializado y otro plano.
 */
public class GameRepository {
    /** Nombre del archivo con el Game serializado. */
    public static final String GAME_FILE_NAME = "game.ser";
    /** Nombre del archivo plano con los datos del jugador. */
    public static final String PLAYER_FILE_NAME = "player.properties";

    private static final String NICKNAME = "nickname";
    private static final String PLAYER_SUNK = "playerSunkShips";
    private static final String COMPUTER_SUNK = "computerSunkShips";
    private static final String STATE = "state";
    private static final String ACTIVE = "ACTIVE";
    private static final String FINISHED = "FINISHED";

    private final Path directory;
    private final Path gameFile;
    private final Path propertiesFile;

    /** Usa la carpeta de guardado del usuario actual. */
    public GameRepository() {
        this(Path.of(System.getProperty("user.home"), ".navalbattle"));
    }

    /**
     * Permite cambiar la carpeta de guardado, por ejemplo en pruebas.
     * @param directory carpeta donde se escribirán ambos archivos
     */
    public GameRepository(Path directory) {
        this.directory = Objects.requireNonNull(directory, "La carpeta de guardado es obligatoria.");
        this.gameFile = directory.resolve(GAME_FILE_NAME);
        this.propertiesFile = directory.resolve(PLAYER_FILE_NAME);
    }

    /**
     * Comprueba si existen los dos archivos del guardado.
     * @return true si ambos archivos están presentes
     */
    public boolean hasSave() {
        return Files.isRegularFile(gameFile) && Files.isRegularFile(propertiesFile);
    }

    /**
     * Guarda el estado completo y reemplaza el guardado anterior.
     * @param game partida que se quiere conservar
     * @param nickname nombre del jugador
     * @throws PersistenceException si el estado o la escritura no son válidos
     */
    public void save(Game game, String nickname) throws PersistenceException {
        validateGame(game);
        String cleanNickname = nickname == null ? "" : nickname.trim();
        if (cleanNickname.isEmpty()) {
            throw new PersistenceException("El nickname no puede estar vacío.");
        }

        Path gameTemp = null;
        Path propertiesTemp = null;
        try {
            Files.createDirectories(directory);
            gameTemp = Files.createTempFile(directory, "game-", ".tmp");
            propertiesTemp = Files.createTempFile(directory, "player-", ".tmp");
            writeGame(gameTemp, game);
            writeProperties(propertiesTemp, game, cleanNickname);
            Files.move(gameTemp, gameFile, StandardCopyOption.REPLACE_EXISTING);
            Files.move(propertiesTemp, propertiesFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            throw new PersistenceException("No se pudo guardar la partida.", error);
        } finally {
            deleteQuietly(gameTemp);
            deleteQuietly(propertiesTemp);
        }
    }

    /**
     * Recupera el último guardado.
     * @return partida guardada, o vacío si todavía no existe ningún archivo
     * @throws PersistenceException si falta un archivo o su contenido no es válido
     */
    public Optional<SavedGame> load() throws PersistenceException {
        boolean gameExists = Files.isRegularFile(gameFile);
        boolean propertiesExists = Files.isRegularFile(propertiesFile);
        if (!gameExists && !propertiesExists) return Optional.empty();
        if (!gameExists || !propertiesExists) {
            throw new PersistenceException("El guardado está incompleto: faltan archivos.");
        }

        Game game;
        Properties properties;
        try {
            properties = readProperties();
            game = readGame();
        } catch (IOException | ClassNotFoundException | IllegalArgumentException error) {
            throw new PersistenceException("No se pudo leer el guardado.", error);
        }
        try {
            return Optional.of(toSavedGame(game, properties));
        } catch (RuntimeException error) {
            throw new PersistenceException("El guardado no tiene un estado válido.", error);
        }
    }

    /**
     * Elimina ambos archivos del guardado si existen.
     * @throws PersistenceException si un archivo no se puede eliminar
     */
    public void deleteSave() throws PersistenceException {
        try {
            Files.deleteIfExists(gameFile);
            Files.deleteIfExists(propertiesFile);
        } catch (IOException error) {
            throw new PersistenceException("No se pudo eliminar el guardado.", error);
        }
    }

    private void writeGame(Path path, Game game) throws IOException {
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(path))) {
            output.writeObject(game);
        }
    }

    private void writeProperties(Path path, Game game, String nickname) throws IOException {
        Properties properties = new Properties();
        properties.setProperty(NICKNAME, nickname);
        properties.setProperty(PLAYER_SUNK, Integer.toString(game.getOpponentBoard().sunkCount()));
        properties.setProperty(COMPUTER_SUNK, Integer.toString(game.getPlayerBoard().sunkCount()));
        properties.setProperty(STATE, game.isFinished() ? FINISHED : ACTIVE);
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            properties.store(writer, "Batalla Naval");
        }
    }

    private Game readGame() throws IOException, ClassNotFoundException {
        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(gameFile))) {
            Object stored = input.readObject();
            if (!(stored instanceof Game game)) {
                throw new IOException("El archivo no contiene una partida.");
            }
            return game;
        }
    }

    private Properties readProperties() throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(propertiesFile, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    private SavedGame toSavedGame(Game game, Properties properties) throws PersistenceException {
        validateGame(game);
        String nickname = required(properties, NICKNAME).trim();
        if (nickname.isEmpty()) {
            throw new PersistenceException("El nickname guardado está vacío.");
        }
        int playerSunk = requiredInt(properties, PLAYER_SUNK);
        int computerSunk = requiredInt(properties, COMPUTER_SUNK);
        String state = required(properties, STATE);

        if (playerSunk != game.getOpponentBoard().sunkCount()
                || computerSunk != game.getPlayerBoard().sunkCount()) {
            throw new PersistenceException("Los barcos hundidos no coinciden con la partida.");
        }
        boolean finished = game.isFinished();
        if (!state.equals(finished ? FINISHED : ACTIVE)) {
            throw new PersistenceException("El estado guardado no coincide con la partida.");
        }
        return new SavedGame(game, nickname, playerSunk, computerSunk);
    }

    private void validateGame(Game game) throws PersistenceException {
        if (game == null) throw new PersistenceException("No hay una partida para guardar.");
        Board player = game.getPlayerBoard();
        Board opponent = game.getOpponentBoard();
        if (player == null || opponent == null || player == opponent) {
            throw new PersistenceException("La partida no tiene dos tableros distintos.");
        }
        if (!player.isComplete() || !opponent.isComplete()
                || !player.isLocked() || !opponent.isLocked()) {
            throw new PersistenceException("La partida no tiene ambas flotas confirmadas.");
        }
        if (player.getFleet().size() != 10 || opponent.getFleet().size() != 10) {
            throw new PersistenceException("La partida no tiene diez barcos por tablero.");
        }
        if (game.getTurn() == null) {
            throw new PersistenceException("La partida no tiene un turno válido.");
        }
    }

    private String required(Properties properties, String key) throws PersistenceException {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new PersistenceException("Falta el dato " + key + " en el guardado.");
        }
        return value;
    }

    private int requiredInt(Properties properties, String key) throws PersistenceException {
        String value = required(properties, key).trim();
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException error) {
            throw new PersistenceException("El dato " + key + " no es un número válido.", error);
        }
    }

    private void deleteQuietly(Path path) {
        if (path == null) return;
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // El temporal no debe ocultar el error original del guardado.
        }
    }
}
