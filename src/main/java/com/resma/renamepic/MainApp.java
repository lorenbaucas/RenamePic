package com.resma.renamepic;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(MainApp.class.getResource("renamepic-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 975, 700);
        stage.setTitle("RenamePic");
        stage.setScene(scene);
        stage.setOnShown(e -> stage.centerOnScreen());
        stage.show();
    }
}
