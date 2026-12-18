package co.edu.univalle.navalbattle.model;

/** Reglas de la flota, compartidas por el tablero y el inventario. */
public enum ShipType {
    /** Una nave de cuatro casillas. */
    AIRCRAFT_CARRIER("Portaaviones", 4, 1),
    /** Dos naves de tres casillas. */
    SUBMARINE("Submarino", 3, 2),
    /** Tres naves de dos casillas. */
    DESTROYER("Destructor", 2, 3),
    /** Cuatro naves individuales. */
    FRIGATE("Fragata", 1, 4);

    /** Nombre que se muestra al jugador. */
    public final String displayName;
    /** Casillas consecutivas por unidad. */
    public final int length;
    /** Unidades de este tipo por jugador. */
    public final int quantity;

    ShipType(String displayName, int length, int quantity) {
        this.displayName = displayName;
        this.length = length;
        this.quantity = quantity;
    }
}
