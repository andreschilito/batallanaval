package co.edu.univalle.navalbattle.exception;

/** Error recuperable al guardar o recuperar una partida. */
public class PersistenceException extends Exception {
    /**
     * Explica el problema de persistencia.
     * @param message aviso para el jugador
     */
    public PersistenceException(String message) {
        super(message);
    }

    /**
     * Conserva la causa original del fallo.
     * @param message aviso para el jugador
     * @param cause error de archivo o de deserialización
     */
    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
