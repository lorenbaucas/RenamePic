module com.resma.renamepic {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.prefs;


    opens com.resma.renamepic to javafx.fxml;
    exports com.resma.renamepic;
}