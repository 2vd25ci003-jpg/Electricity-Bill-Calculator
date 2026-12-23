package com.student.electricity.desktop;

import javafx.application.Application;

/**
 * Non-Application entry point for fat JAR and jpackage Windows executable packaging.
 */
public class DesktopLauncher {
    public static void main(String[] args) {
        Application.launch(EbmsDesktopApp.class, args);
    }
}
