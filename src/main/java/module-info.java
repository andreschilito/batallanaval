/** Juego de Batalla Naval en JavaFX. */
module co.edu.univalle.navalbattle {
    requires javafx.controls;
    requires javafx.fxml;
    exports co.edu.univalle.navalbattle;
    opens co.edu.univalle.navalbattle.controller to javafx.fxml;
}
