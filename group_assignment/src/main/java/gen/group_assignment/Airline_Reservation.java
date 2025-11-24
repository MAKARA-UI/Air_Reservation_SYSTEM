package gen.group_assignment;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class Airline_Reservation extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        // Start with login screen
        showLoginScreen();
    }

    private void showLoginScreen() throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("login.fxml"));
        Parent root = fxmlLoader.load();

        Scene scene = new Scene(root);
        Stage loginStage = new Stage();
        loginStage.setTitle("MATSEPE Airlines - Login");
        loginStage.setScene(scene);
        loginStage.setResizable(false);
        loginStage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}