module gen.group_assignment {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens gen.group_assignment to javafx.fxml;
    opens gen.group_assignment.controller to javafx.fxml;
    opens gen.group_assignment.model to javafx.base;

    exports gen.group_assignment;
    exports gen.group_assignment.controller;
    exports gen.group_assignment.model;
    exports gen.group_assignment.dao;
    exports gen.group_assignment.util;
}