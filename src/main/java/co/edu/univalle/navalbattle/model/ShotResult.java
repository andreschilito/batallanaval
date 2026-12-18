package co.edu.univalle.navalbattle.model;

/** Resultados posibles de un disparo válido. */
public enum ShotResult {
    /** Casilla vacía. */
    MISS("Agua"),
    /** Nave con secciones intactas. */
    HIT("Tocado"),
    /** Última sección alcanzada. */
    SUNK("Hundido");

    /** Resultado en español para la ventana. */
    public final String displayName;

    ShotResult(String displayName) {
        this.displayName = displayName;
    }
}
