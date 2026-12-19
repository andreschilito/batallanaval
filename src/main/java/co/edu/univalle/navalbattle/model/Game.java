package co.edu.univalle.navalbattle.model;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;
import co.edu.univalle.navalbattle.exception.InvalidShotException;
import java.io.Serializable;

/** Fachada que coordina los disparos y turnos de ambos tableros. */
public class Game implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Estado del combate desde el punto de vista del jugador. */
    public enum Turn {
        /** El jugador elige la siguiente casilla. */
        PLAYER,
        /** La máquina debe responder. */
        COMPUTER,
        /** Se hundió la flota rival. */
        WON,
        /** Se hundió la flota propia. */
        LOST
    }

    private final Board player;
    private final Board opponent;
    private Turn turn = Turn.PLAYER;

    /**
     * Comienza el combate con ambas flotas bloqueadas.
     * @param player tablero del jugador
     * @param opponent tablero de la máquina
     * @throws InvalidPlacementException si falta algún barco
     */
    public Game(Board player, Board opponent) throws InvalidPlacementException {
        if (player == opponent) throw new IllegalArgumentException("Los tableros deben ser distintos.");
        if (!player.isComplete() || !opponent.isComplete()) {
            throw new InvalidPlacementException("Ambas flotas deben estar completas.");
        }
        this.player = player;
        this.opponent = opponent;
        player.lockFleet();
        opponent.lockFleet();
    }

    /**
     * Consulta el tablero propio.
     * @return tablero del jugador
     */
    public Board getPlayerBoard() { return player; }

    /**
     * Consulta el tablero rival.
     * @return tablero de la máquina
     */
    public Board getOpponentBoard() { return opponent; }

    /**
     * Indica si la partida ya terminó.
     * @return true si el jugador ganó o perdió
     */
    public boolean isFinished() { return turn == Turn.WON || turn == Turn.LOST; }

    /**
     * Consulta el estado actual.
     * @return turno o resultado final
     */
    public Turn getTurn() { return turn; }

    /**
     * Dispara al tablero contrario. Solo el agua entrega el turno al otro jugador.
     * @param shooter participante que intenta disparar
     * @param row fila de 0 a 9
     * @param column columna de 0 a 9
     * @return resultado del disparo
     * @throws InvalidShotException si el turno o la casilla son inválidos
     */
    public ShotResult shoot(Turn shooter, int row, int column) throws InvalidShotException {
        if (turn == Turn.WON || turn == Turn.LOST) throw new InvalidShotException("La partida terminó.");
        if (shooter != turn) throw new InvalidShotException("Espera tu turno.");

        Board target = turn == Turn.PLAYER ? opponent : player;
        ShotResult result = target.receiveShot(row, column);
        if (target.sunkCount() == target.getFleet().size()) {
            turn = turn == Turn.PLAYER ? Turn.WON : Turn.LOST;
        } else if (result == ShotResult.MISS) {
            turn = turn == Turn.PLAYER ? Turn.COMPUTER : Turn.PLAYER;
        }
        return result;
    }
}
