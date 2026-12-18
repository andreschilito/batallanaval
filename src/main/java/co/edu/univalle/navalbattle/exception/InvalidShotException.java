package co.edu.univalle.navalbattle.exception;

/** Un intento de disparo inválido deja la partida sin cambios. */
public class InvalidShotException extends Exception {
    /**
     * Explica por qué se rechazó el disparo.
     * @param message aviso para el jugador
     */
    public InvalidShotException(String message) {
        super(message);
    }
}
