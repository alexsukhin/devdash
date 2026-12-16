module com.example.devdash {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.desktop;
    requires java.naming;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.fontawesome5; // or javafx:run leaves the icons where they cannot be found
    requires org.kohsuke.github.api;
    requires com.sun.jna;
    requires com.sun.jna.platform;

    opens com.example.devdash to javafx.fxml;
    exports com.example.devdash;
    exports com.example.devdash.controller;
    opens com.example.devdash.controller to javafx.fxml;
    exports com.example.devdash.controller.cards;
    opens com.example.devdash.controller.cards to javafx.fxml;
    exports com.example.devdash.controller.cards.pomodoro;
    opens com.example.devdash.controller.cards.pomodoro to javafx.fxml;
    exports com.example.devdash.controller.cards.todo;
    opens com.example.devdash.controller.cards.todo to javafx.fxml;
    exports com.example.devdash.controller.cards.github;
    opens com.example.devdash.controller.cards.github to javafx.fxml;
    exports com.example.devdash.controller.cards.typingtest;
    opens com.example.devdash.controller.cards.typingtest to javafx.fxml;
    exports com.example.devdash.model.auth;
    exports com.example.devdash.model.github;
    exports com.example.devdash.model.pomodoro;
    exports com.example.devdash.model.todo;
    exports com.example.devdash.model.typingtest;
    exports com.example.devdash.helper.ui;
    exports com.example.devdash.helper.data;
}
