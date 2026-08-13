package com.restaurant.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Resolves application directories relative to the install folder so the
 * system works offline after jpackage or a portable ZIP install.
 */
public final class AppPaths {
    private static Path appHome;

    private AppPaths() {
    }

    public static synchronized Path getAppHome() {
        if (appHome != null) {
            return appHome;
        }

        String override = System.getProperty("restaurant.home");
        if (override != null && !override.isBlank()) {
            appHome = Paths.get(override).toAbsolutePath().normalize();
            return ensureLayout(appHome);
        }

        String jpackageAppDir = System.getProperty("jpackage.app-path");
        if (jpackageAppDir != null) {
            Path exe = Paths.get(jpackageAppDir).toAbsolutePath();
            Path parent = exe.getParent();
            if (parent != null) {
                appHome = parent;
                return ensureLayout(appHome);
            }
        }

        try {
            Path codeSource = Paths.get(AppPaths.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            if (Files.isRegularFile(codeSource) && codeSource.toString().endsWith(".jar")) {
                Path parent = codeSource.getParent();
                // jpackage layout: app/restaurant-management.jar
                if (parent != null && "app".equalsIgnoreCase(parent.getFileName().toString())
                        && parent.getParent() != null) {
                    appHome = parent.getParent();
                } else {
                    appHome = parent != null ? parent : Paths.get(System.getProperty("user.dir"));
                }
                return ensureLayout(appHome);
            }
        } catch (Exception ignored) {
            // Fall through to working directory.
        }

        appHome = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
        return ensureLayout(appHome);
    }

    public static Path getDatabaseFile() {
        return getAppHome().resolve("database").resolve("restaurant.accdb");
    }

    public static Path getDatabaseDir() {
        return getAppHome().resolve("database");
    }

    public static Path getLogDir() {
        return getAppHome().resolve("logs");
    }

    public static Path getLogFile() {
        return getLogDir().resolve("restaurant.log");
    }

    public static Path getConfigDir() {
        return getAppHome().resolve("config");
    }

    public static Path getBackupDir() {
        return getAppHome().resolve("backups");
    }

    public static Path getReceiptsDir() {
        return getAppHome().resolve("receipts");
    }

    public static Path getExportsDir() {
        return getAppHome().resolve("exports");
    }

    private static Path ensureLayout(Path home) {
        try {
            Files.createDirectories(home.resolve("database"));
            Files.createDirectories(home.resolve("logs"));
            Files.createDirectories(home.resolve("config"));
            Files.createDirectories(home.resolve("backups"));
            Files.createDirectories(home.resolve("receipts"));
            Files.createDirectories(home.resolve("exports"));
        } catch (Exception ignored) {
            // Directories are created again later with user-facing errors.
        }
        return home;
    }
}
