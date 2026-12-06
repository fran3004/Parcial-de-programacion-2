package com.elcacique.parking;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class Main extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        Label welcomeLabel = new Label("Parqueadero El Cacique");
        StackPane root = new StackPane(welcomeLabel);
        Scene scene = new Scene(root, 960, 640);

        stage.setTitle("Parqueadero El Cacique");
        stage.setScene(scene);
        stage.show();
    }
}
