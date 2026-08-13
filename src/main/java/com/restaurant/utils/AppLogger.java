package com.restaurant.utils;

import com.restaurant.config.AppPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * File-backed logger. Technical details go to logs/restaurant.log;
 * callers should show a short message to the user instead of a stack trace.
 */
public final class AppLogger {
    private static final Logger LOGGER = Logger.getLogger("com.restaurant");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static volatile boolean initialized;

    private AppLogger() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        try {
            Files.createDirectories(AppPaths.getLogDir());
            FileHandler handler = new FileHandler(AppPaths.getLogFile().toString(), 2_000_000, 3, true);
            handler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(handler);
            LOGGER.setUseParentHandlers(false);
            LOGGER.setLevel(Level.INFO);
            initialized = true;
            info("Logger started at " + LocalDateTime.now().format(TS));
        } catch (IOException e) {
            LOGGER.addHandler(new java.util.logging.ConsoleHandler());
            LOGGER.warning("Could not open log file: " + e.getMessage());
            initialized = true;
        }
    }

    public static void info(String message) {
        init();
        LOGGER.info(message);
    }

    public static void warn(String message) {
        init();
        LOGGER.warning(message);
    }

    public static void error(String message, Throwable t) {
        init();
        LOGGER.log(Level.SEVERE, message, t);
    }
}
