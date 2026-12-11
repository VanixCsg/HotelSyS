package com.sistemahotelero.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Database {
    private static final Properties CONFIG = loadConfig();
    private static final String URL = value("db.url", "HOTEL_DB_URL",
            "jdbc:mysql://127.0.0.1:3306/sistema_hotelero?useUnicode=true&characterEncoding=UTF-8&serverTimezone=America/Panama&connectTimeout=5000&socketTimeout=10000");
    private static final String USER = value("db.username", "HOTEL_DB_USER", "root");
    private static final String PASSWORD = value("db.password", "HOTEL_DB_PASSWORD", "");

    private Database() {}

    public static java.sql.Connection getConnection() throws java.sql.SQLException {
        return java.sql.DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private static Properties loadConfig() {
        Properties properties = new Properties();
        Path path = Path.of("config.properties");
        if (Files.isRegularFile(path)) {
            try (InputStream input = Files.newInputStream(path)) {
                properties.load(input);
            } catch (IOException ex) {
                throw new IllegalStateException("No se pudo leer Java/config.properties", ex);
            }
        }
        return properties;
    }

    private static String value(String key, String environmentName, String defaultValue) {
        String fromEnvironment = System.getenv(environmentName);
        if (fromEnvironment != null && !fromEnvironment.isBlank()) return fromEnvironment.trim();
        String fromFile = CONFIG.getProperty(key);
        return fromFile == null ? defaultValue : fromFile.trim();
    }
}
