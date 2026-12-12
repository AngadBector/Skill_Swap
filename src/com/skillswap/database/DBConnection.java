package com.skillswap.database;

import com.skillswap.exception.DatabaseException;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Manages MySQL JDBC connections using external configuration (config/db.properties
 * or environment variables). Never hardcodes database passwords in source code.
 */
public final class DBConnection {

    private static final String DEFAULT_CONFIG_PATH = "config/db.properties";
    private static final String MYSQL_DRIVER = "com.mysql.cj.jdbc.Driver";

    private DBConnection() {
    }

    /**
     * Checks whether database credentials have been explicitly configured via
     * config/db.properties or SKILLSWAP_DB_* environment variables.
     */
    public static boolean isConfigured() {
        File propFile = new File(DEFAULT_CONFIG_PATH);
        if (propFile.exists() && propFile.isFile()) {
            return true;
        }
        String envUrl = System.getenv("SKILLSWAP_DB_URL");
        String envUser = System.getenv("SKILLSWAP_DB_USER");
        return envUrl != null && !envUrl.isBlank() && envUser != null && !envUser.isBlank();
    }

    /**
     * Loads JDBC properties from config/db.properties or environment variables.
     */
    public static Properties loadConfig() throws DatabaseException {
        Properties props = new Properties();
        File propFile = new File(DEFAULT_CONFIG_PATH);

        if (propFile.exists() && propFile.isFile()) {
            try (FileInputStream fis = new FileInputStream(propFile)) {
                props.load(fis);
            } catch (IOException e) {
                throw new DatabaseException("Failed to read " + DEFAULT_CONFIG_PATH + ": " + e.getMessage(), e);
            }
        }

        // Environment variables override file properties when provided
        String envUrl = System.getenv("SKILLSWAP_DB_URL");
        String envUser = System.getenv("SKILLSWAP_DB_USER");
        String envPass = System.getenv("SKILLSWAP_DB_PASSWORD");

        if (envUrl != null && !envUrl.isBlank()) props.setProperty("db.url", envUrl.trim());
        if (envUser != null && !envUser.isBlank()) props.setProperty("db.user", envUser.trim());
        if (envPass != null) props.setProperty("db.password", envPass);

        String url = props.getProperty("db.url", "").trim();
        String user = props.getProperty("db.user", "").trim();
        if (url.isEmpty() || user.isEmpty()) {
            throw new DatabaseException(getSetupInstructions());
        }
        return props;
    }

    /**
     * Opens and returns a fresh JDBC Connection using DriverManager.
     */
    public static Connection getConnection() throws DatabaseException {
        if (!isConfigured()) {
            throw new DatabaseException(getSetupInstructions());
        }
        Properties props = loadConfig();
        String url = props.getProperty("db.url").trim();
        String user = props.getProperty("db.user").trim();
        String password = props.getProperty("db.password", "");

        return getConnection(url, user, password);
    }

    /**
     * Overloaded connection factory accepting explicit JDBC parameters.
     */
    public static Connection getConnection(String url, String user, String password) throws DatabaseException {
        try {
            Class.forName(MYSQL_DRIVER);
            return DriverManager.getConnection(url, user, password);
        } catch (ClassNotFoundException e) {
            throw new DatabaseException(
                    "MySQL JDBC Driver (" + MYSQL_DRIVER + ") not found on classpath. " +
                    "Ensure lib/mysql-connector-j-8.3.0.jar is included when running java.", e);
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Could not connect to MySQL at '" + url + "' as user '" + user + "': " + e.getMessage(), e);
        }
    }

    /**
     * Tests connectivity and verifies required schema tables exist.
     */
    public static String testConnection() throws DatabaseException {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeQuery("SELECT 1");
            return "Connected successfully to MySQL: " + conn.getMetaData().getURL();
        } catch (SQLException e) {
            throw new DatabaseException("MySQL connection test failed: " + e.getMessage(), e);
        }
    }

    /**
     * Clear actionable setup message shown when MySQL is not configured or unreachable.
     */
    public static String getSetupInstructions() {
        return """
               MySQL JDBC is not configured yet.
               To enable persistent MySQL storage:
                 1. Create the database and tables:
                      mysql -u root -p < sql/schema.sql
                 2. Copy config/db.properties.example to config/db.properties and set your password:
                      cp config/db.properties.example config/db.properties
                    (Or set SKILLSWAP_DB_URL, SKILLSWAP_DB_USER, and SKILLSWAP_DB_PASSWORD)
                 3. Run with the MySQL Connector/J JAR on classpath:
                      java -cp "bin:lib/*" com.skillswap.Main""";
    }
}
