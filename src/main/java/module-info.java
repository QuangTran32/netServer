module com.example.netcafe.netserver {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    requires eu.hansolo.tilesfx;
    requires eu.hansolo.fx.countries;

    opens com.example.netcafe.netserver to javafx.fxml, javafx.base;
    exports com.example.netcafe.netserver;
}