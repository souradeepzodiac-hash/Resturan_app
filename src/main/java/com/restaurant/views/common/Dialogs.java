package com.restaurant.views.common;

import com.restaurant.utils.AppException;
import com.restaurant.utils.AppLogger;
import com.restaurant.utils.ValidationException;

import javax.swing.JOptionPane;
import java.awt.Component;

public final class Dialogs {
    private Dialogs() {
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Restaurant Management", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Please check", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Something went wrong", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static void handle(Component parent, Exception ex) {
        if (ex instanceof ValidationException) {
            warn(parent, ex.getMessage());
            return;
        }
        if (ex instanceof AppException) {
            error(parent, ex.getMessage());
            return;
        }
        AppLogger.error("Unexpected error", ex);
        error(parent, "An unexpected error occurred. Details were written to the log file.");
    }
}
