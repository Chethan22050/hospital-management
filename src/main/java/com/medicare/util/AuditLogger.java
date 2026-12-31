package com.medicare.util;

import com.medicare.config.AppConfig;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * File-based audit logger demonstrating Core Java NIO and BufferedWriter File Handling.
 */
public final class AuditLogger {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private AuditLogger() {
    }

    public static synchronized void log(String actor, String action, String details) {
        Path logPath = Paths.get(AppConfig.getAuditLogPath());
        try {
            if (logPath.getParent() != null) {
                Files.createDirectories(logPath.getParent());
            }
            String line = String.format("[%s] ACTOR=%s | ACTION=%s | %s",
                    LocalDateTime.now().format(TS_FMT),
                    actor != null ? actor : "SYSTEM",
                    action,
                    details);
            try (BufferedWriter writer = Files.newBufferedWriter(
                    logPath,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND)) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException ex) {
            System.err.println("Audit log write failed: " + ex.getMessage());
        }
    }
}
