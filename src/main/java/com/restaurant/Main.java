package com.restaurant;

import com.formdev.flatlaf.FlatLightLaf;
import com.restaurant.config.AppPaths;
import com.restaurant.config.SettingsCache;
import com.restaurant.database.DatabaseManager;
import com.restaurant.utils.AppLogger;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.login.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;

/**
 * Application entry point. Initializes logging, the Access database and the login window.
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            AppLogger.error("Uncaught exception on " + thread.getName(), error);
            Dialogs.error(null, "An unexpected error occurred. Details were written to the log file.");
        });
        AppLogger.init();
        AppLogger.info("Starting Restaurant Management System from " + AppPaths.getAppHome());
        try {
            FlatLightLaf.setup();
            UIManager.put("Component.arc", 12);
            UIManager.put("Button.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("Component.focusColor", UITheme.ACCENT);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("Panel.background", Color.WHITE);
        } catch (Exception e) {
            AppLogger.warn("Could not install FlatLaf: " + e.getMessage());
        }
        try {
            DatabaseManager.initialize();
            SettingsCache.reload();
        } catch (Exception e) {
            AppLogger.error("Database startup failed", e);
            Dialogs.error(null, e.getMessage() == null
                    ? "The database could not be opened."
                    : e.getMessage());
            return;
        }
        SwingUtilities.invokeLater(() -> {
            LoginFrame login = new LoginFrame();
            login.setVisible(true);
        });
    }
}
