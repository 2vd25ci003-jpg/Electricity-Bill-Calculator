package com.student.electricity;

import com.student.electricity.config.ThemeManager;
import com.student.electricity.controllers.AppController;
import com.student.electricity.ui.MainFrame;

import javax.swing.*;

/**
 * Entry point for Electricity Billing Management System V2.0.
 */
public class Main {
    public static void main(String[] args) {
        AppController controller = new AppController();
        ThemeManager.ThemeMode savedTheme = controller.getSettingsService().getSavedTheme();

        SwingUtilities.invokeLater(() -> {
            ThemeManager.applyTheme(savedTheme);
            MainFrame frame = new MainFrame(controller);
            frame.setVisible(true);
        });
    }
}
