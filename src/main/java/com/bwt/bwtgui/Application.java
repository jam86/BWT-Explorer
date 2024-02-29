package com.bwt.bwtgui;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.*;

import java.io.*;

public class Application extends javafx.application.Application {
    private static Application instance;

    public static Application getInstance() {
        return instance;
    }

    public void start(Stage stage) throws IOException {
        instance = this;

        FXMLLoader fxmlLoader = new FXMLLoader(Application.class.getResource("interface.fxml"));
        Scene scene = new Scene(fxmlLoader.load());
        InterfaceController controller = fxmlLoader.getController();
        controller.setStage(stage);

        String css = Objects.requireNonNull(this.getClass().getResource("style.css")).toExternalForm();
        scene.getStylesheets().add(css);

        stage.setTitle("BWT explorer");
        stage.setScene(scene);
        stage.show();
    }

    public void stop() {
        Platform.exit();
        System.exit(0);
    }

    public static void main(String[] args) {
        launch();
    }

}
