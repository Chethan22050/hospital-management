package com.medicare.config;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.Properties;

/**
 * Loads application and database settings from config.properties on the classpath.
 */
public final class AppConfig {

    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream is = AppConfig.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (is != null) {
                PROPERTIES.load(is);
            }
        } catch (IOException ex) {
            System.err.println("Warning: Could not load config.properties: " + ex.getMessage());
        }
    }

    private AppConfig() {
    }

    public static String get(String key, String defaultValue) {
        String envOverride = System.getProperty(key);
        if (envOverride != null && !envOverride.isBlank()) {
            return envOverride.trim();
        }
        return PROPERTIES.getProperty(key, defaultValue).trim();
    }

    public static String getDbUrl() {
        return get("db.url", "jdbc:mysql://localhost:3306/medicare_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata");
    }

    public static String getDbUsername() {
        return get("db.username", "medicare_user");
    }

    public static String getDbPassword() {
        return get("db.password", "Medicare@2026");
    }

    public static String getHospitalName() {
        return get("app.hospital.name", "Medicare Smart Clinic, Chikkamagaluru");
    }

    public static String getHospitalAddress() {
        return get("app.hospital.address", "MG Road, Chikkamagaluru, Karnataka - 577101");
    }

    public static String getHospitalPhone() {
        return get("app.hospital.phone", "+91-8262-234567");
    }

    public static BigDecimal getTaxRate() {
        try {
            return new BigDecimal(get("app.tax.rate", "0.05"));
        } catch (NumberFormatException ex) {
            return new BigDecimal("0.05");
        }
    }

    public static String getAuditLogPath() {
        return get("app.audit.log.path", "logs/medicare-audit.log");
    }

    public static String getInvoiceExportDir() {
        return get("app.invoice.export.dir", "invoices");
    }
}
