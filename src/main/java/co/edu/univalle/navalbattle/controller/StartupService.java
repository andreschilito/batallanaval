package co.edu.univalle.navalbattle.controller;

import co.edu.univalle.navalbattle.exception.PersistenceException;
import co.edu.univalle.navalbattle.model.Game;
import co.edu.univalle.navalbattle.persistence.GameRepository;
import co.edu.univalle.navalbattle.persistence.SavedGame;

import java.util.Objects;
import java.util.Optional;

/**
 * Decide qué hacer al iniciar la aplicación a partir del último guardado.
 */
public class StartupService {
    /** Situación encontrada al consultar el guardado. */
    public enum State {
        /** Todavía no existe una partida guardada. */
        NO_SAVE,
        /** Hay una partida en curso que puede continuarse. */
        ACTIVE,
        /** La partida guardada ya terminó y no debe continuarse. */
        FINISHED,
        /** El guardado está incompleto, corrupto o es incoherente. */
        CORRUPT
    }

    /**
     * Resultado de inspeccionar el guardado.
     * @param state situación detectada
     * @param savedGame partida recuperada; puede ser null si no se pudo cargar
     * @param message explicación para el jugador
     */
    public record Status(State state, SavedGame savedGame, String message) {
        /** Valida los datos obligatorios del resultado. */
        public Status {
            Objects.requireNonNull(state, "El estado es obligatorio.");
            Objects.requireNonNull(message, "El mensaje es obligatorio.");
        }
    }

    private final GameRepository repository;

    /**
     * Crea el servicio usando el repositorio indicado.
     * @param repository origen del guardado
     */
    public StartupService(GameRepository repository) {
        this.repository = Objects.requireNonNull(repository, "El repositorio es obligatorio.");
    }

    /**
     * Consulta el guardado y clasifica el arranque sin modificar los archivos.
     * @return estado del arranque con la partida recuperada o el aviso correspondiente
     */
    public Status inspect() {
        try {
            Optional<SavedGame> loaded = repository.load();
            if (loaded.isEmpty()) {
                return new Status(State.NO_SAVE, null, "No hay una partida guardada.");
            }
            SavedGame saved = loaded.get();
            if (saved.isFinished()) {
                String result = saved.game().getTurn() == Game.Turn.WON ? "ganaste" : "perdiste";
                return new Status(State.FINISHED, saved,
                        "La partida anterior ya terminó (" + result + ").");
            }
            return new Status(State.ACTIVE, saved,
                    "Hay una partida activa de " + saved.nickname() + ".");
        } catch (PersistenceException error) {
            return new Status(State.CORRUPT, null,
                    "No se pudo recuperar la partida guardada: " + error.getMessage());
        }
    }

    /**
     * Elimina el guardado anterior antes de comenzar una partida nueva.
     * @throws PersistenceException si los archivos no se pueden eliminar
     */
    public void discardSavedGame() throws PersistenceException {
        repository.deleteSave();
    }
}
