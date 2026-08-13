package com.restaurant.services;

import com.restaurant.config.AppPaths;
import com.restaurant.database.DatabaseManager;
import com.restaurant.security.AppModule;
import com.restaurant.security.SessionContext;
import com.restaurant.utils.AppException;
import com.restaurant.utils.AppLogger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class BackupService {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    public Path backupTo(Path destinationDir) {
        SessionContext.require(AppModule.BACKUP);
        try {
            Files.createDirectories(destinationDir);
            Path source = DatabaseManager.getDatabasePath();
            if (!Files.exists(source)) {
                throw new AppException("The database file was not found.");
            }
            DatabaseManager.closeQuietly();
            Path target = destinationDir.resolve("restaurant-backup-" + LocalDateTime.now().format(STAMP) + ".accdb");
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            AppLogger.info("Database backed up to " + target);
            return target;
        } catch (IOException e) {
            AppLogger.error("Backup failed", e);
            throw new AppException("The backup could not be saved. Choose another folder and try again.");
        } finally {
            DatabaseManager.reopen();
        }
    }

    public void restoreFrom(Path backupFile) {
        SessionContext.require(AppModule.BACKUP);
        if (backupFile == null || !Files.exists(backupFile) || !Files.isRegularFile(backupFile)) {
            throw new AppException("Select a valid backup file.");
        }
        String name = backupFile.getFileName().toString().toLowerCase();
        if (!name.endsWith(".accdb") && !name.endsWith(".mdb")) {
            throw new AppException("Restore files must be an Access database (.accdb).");
        }
        try {
            byte[] header = Files.readAllBytes(backupFile);
            if (header.length < 64) {
                throw new AppException("That file is not a valid Access database.");
            }
            String magic = new String(header, 4, 15, java.nio.charset.StandardCharsets.US_ASCII);
            if (!magic.contains("Standard ACE") && !magic.contains("Standard Jet")) {
                throw new AppException("That file is not a valid Access database.");
            }
        } catch (AppException e) {
            throw e;
        } catch (IOException e) {
            throw new AppException("The backup file could not be read.");
        }
        Path live = DatabaseManager.getDatabasePath();
        try {
            DatabaseManager.closeQuietly();
            Path safety = AppPaths.getBackupDir().resolve("pre-restore-" + LocalDateTime.now().format(STAMP) + ".accdb");
            Files.createDirectories(safety.getParent());
            if (Files.exists(live)) {
                Files.copy(live, safety, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.copy(backupFile, live, StandardCopyOption.REPLACE_EXISTING);
            AppLogger.info("Database restored from " + backupFile);
        } catch (IOException e) {
            AppLogger.error("Restore failed", e);
            throw new AppException("The database could not be restored. The previous file was left in the backups folder if possible.");
        } finally {
            DatabaseManager.reopen();
            com.restaurant.database.SchemaInitializer.ensureSchemaSafe();
        }
    }
}
