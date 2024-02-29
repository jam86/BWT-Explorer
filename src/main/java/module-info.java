module com.bwt.bwtgui {
    requires javafx.base;
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires org.json;


    opens com.bwt.bwtgui to javafx.fxml;
    exports com.bwt.bwtgui;
    exports BWT;
}