package com.student.electricity.desktop;

import com.student.electricity.desktop.javafx.MainShellView;
import com.student.electricity.desktop.sync.LocalDatabase;
import com.student.electricity.desktop.sync.SyncClient;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX Desktop Application for Electricity Billing Management System V3.0 (Graphite Luxe).
 */
public class EbmsDesktopApp extends Application {
    @Override
    public void start(Stage stage) {
        LocalDatabase localDb = new LocalDatabase();
        SyncClient syncClient = new SyncClient();
        MainShellView root = new MainShellView(localDb, syncClient);

        Scene scene = new Scene(root, 1280, 780);
        var css = getClass().getResource("/styles/graphite-luxe.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        stage.setTitle("Electricity Billing Management System V3.0 - Graphite Luxe");
        stage.setMinWidth(1040);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
    }
}
