package co.edu.univalle.navalbattle.persistence;

import co.edu.univalle.navalbattle.model.Game;

/**
 * Estado completo recuperado de los archivos de guardado.
 * @param game partida con ambos tableros y el turno
 * @param nickname nombre del jugador
 * @param playerSunkShips barcos rivales hundidos por el jugador
 * @param computerSunkShips barcos del jugador hundidos por la máquina
 */
public record SavedGame(Game game, String nickname, int playerSunkShips, int computerSunkShips) {
    /**
     * Indica si la partida recuperada ya terminó.
     * @return true si el turno es WON o LOST
     */
    public boolean isFinished() {
        return game.isFinished();
    }
}
