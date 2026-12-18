package co.edu.univalle.navalbattle.exception;

/** Excepción marcada para acciones que el jugador puede corregir. */
public class InvalidPlacementException extends Exception {
    /**
     * Describe un error de juego recuperable.
     * @param message instrucción que se mostrará al jugador
     */
    public InvalidPlacementException(String message) {
        super(message);
    }
}
