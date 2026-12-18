package co.edu.univalle.navalbattle.model;

import co.edu.univalle.navalbattle.exception.InvalidPlacementException;

/** Permite sustituir las decisiones del rival sin cambiar las reglas del combate. */
public interface OpponentStrategy {
    /**
     * Coordenadas de un disparo.
     * @param row fila de 0 a 9
     * @param column columna de 0 a 9
     */
    record Cell(int row, int column) {}

    /**
     * Distribuye las naves de la máquina.
     * @return tablero con diez barcos
     * @throws InvalidPlacementException si alguna posición es inválida
     */
    Board createBoard() throws InvalidPlacementException;

    /**
     * Selecciona el próximo objetivo.
     * @param target tablero del jugador
     * @return casilla sin disparos
     */
    Cell chooseTarget(Board target);
}
