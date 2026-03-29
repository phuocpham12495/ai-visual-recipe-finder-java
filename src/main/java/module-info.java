module com.recipefinder {
    requires javafx.controls;
    requires java.sql;
    requires com.google.gson;
    requires java.net.http;

    opens com.recipefinder to javafx.graphics;
    exports com.recipefinder;
    exports com.recipefinder.model;
    exports com.recipefinder.db;
    exports com.recipefinder.service;
    exports com.recipefinder.view;
}
