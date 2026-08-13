package com.restaurant.database;

import com.restaurant.config.AppPaths;
import com.restaurant.utils.AppException;
import com.restaurant.utils.AppLogger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Central UCanAccess connection manager. The database file lives under
 * database/restaurant.accdb relative to the application home.
 */
public final class DatabaseManager {
    private static final Object LOCK = new Object();
    private static Connection connection;
    private static Path databasePath;

    private DatabaseManager() {
    }

    public static void initialize() {
        initialize(AppPaths.getDatabaseFile());
    }

    public static void initialize(Path path) {
        databasePath = Objects.requireNonNull(path).toAbsolutePath().normalize();
        String raw = databasePath.toString();
        if (raw.indexOf(';') >= 0 || raw.indexOf('?') >= 0) {
            throw new AppException("The database path is invalid.");
        }
        try {
            Files.createDirectories(databasePath.getParent());
            Class.forName("net.ucanaccess.jdbc.UcanaccessDriver");
            openConnection();
            SchemaInitializer.ensureSchema(getConnection());
        } catch (ClassNotFoundException e) {
            AppLogger.error("UCanAccess driver is missing", e);
            throw new AppException("The database driver could not be loaded. Reinstall the application.");
        } catch (SQLException e) {
            throw translate(e);
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            AppLogger.error("Failed to initialize database at " + databasePath, e);
            throw new AppException("The database could not be opened. Check that the file exists and is not locked.");
        }
    }

    public static Connection getConnection() {
        synchronized (LOCK) {
            try {
                if (connection == null || connection.isClosed()) {
                    openConnection();
                }
                return connection;
            } catch (SQLException e) {
                throw translate(e);
            }
        }
    }

    public static Path getDatabasePath() {
        if (databasePath == null) {
            databasePath = AppPaths.getDatabaseFile();
        }
        return databasePath;
    }

    public static void closeQuietly() {
        synchronized (LOCK) {
            if (connection != null) {
                try {
                    connection.close();
                } catch (SQLException e) {
                    AppLogger.warn("Error closing database: " + e.getMessage());
                } finally {
                    connection = null;
                }
            }
        }
    }

    public static void reopen() {
        closeQuietly();
        openConnection();
    }

    private static void openConnection() {
        synchronized (LOCK) {
            try {
                if (connection != null && !connection.isClosed()) {
                    return;
                }
                boolean exists = Files.exists(databasePath);
                String url = "jdbc:ucanaccess://" + databasePath.toString().replace("\\", "/")
                        + ";immediatelyReleaseResources=true";
                if (!exists) {
                    url += ";newDatabaseVersion=V2010";
                }
                connection = DriverManager.getConnection(url);
                connection.setAutoCommit(true);
                AppLogger.info("Opened database " + databasePath);
            } catch (SQLException e) {
                throw translate(e);
            }
        }
    }

    public static AppException translate(SQLException e) {
        String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
        AppLogger.error("SQL error: " + e.getMessage(), e);
        if (message.contains("already in use") || message.contains("locked") || message.contains("sharing violation")) {
            return new AppException("The database is locked by another program. Close Microsoft Access or other copies of this application and try again.", e);
        }
        if (message.contains("not found") || message.contains("cannot find") || message.contains("does not exist")) {
            return new AppException("The database file could not be found. Restore a backup or reinstall the application.", e);
        }
        return new AppException("A database error occurred. Details were written to the log file.", e);
    }
}
