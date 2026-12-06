package com.elcacique.parking;

import com.elcacique.parking.exceptions.DataAccessException;
import com.elcacique.parking.services.IParkingService;
import com.elcacique.parking.services.ParkingServiceImpl;
import com.elcacique.parking.ui.MainView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.InputStream;
import java.net.URL;

public class Main extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        // Evita que un error no controlado cierre la aplicacion
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText("Ocurrió un error inesperado");
            alert.setContentText(throwable.getMessage() != null
                    ? throwable.getMessage()
                    : "Consulte los datos ingresados e intente nuevamente.");
            applyAppTheme(alert, stage);
            alert.showAndWait();
        }));

        try {
            IParkingService parkingService = new ParkingServiceImpl();
            MainView mainView = new MainView(parkingService);

            Scene scene = new Scene(mainView.build(), 1180, 690);
            URL cssUrl = getClass().getResource("/styles/theme.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            }

            InputStream iconStream = getClass().getResourceAsStream("/images/logo.jpg");
            if (iconStream != null) {
                stage.getIcons().add(new Image(iconStream));
            }

            mainView.setOwnerStage(stage);

            stage.setTitle("Parqueadero El Cacique");
            stage.setMinWidth(980);
            stage.setMinHeight(640);
            stage.setScene(scene);
            stage.centerOnScreen();
            stage.show();

            Platform.runLater(mainView::showStartupWarningsIfAny);
        } catch (DataAccessException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error de archivos");
            alert.setHeaderText("No se pudieron cargar los datos del parqueadero");
            alert.setContentText(e.getMessage());
            applyAppTheme(alert, stage);
            alert.showAndWait();
        }
    }

    private void applyAppTheme(Alert alert, Stage owner) {
        URL cssUrl = getClass().getResource("/styles/theme.css");
        if (cssUrl != null) {
            alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }
        if (owner != null && owner.isShowing()) {
            alert.initOwner(owner);
        }
    }
}
