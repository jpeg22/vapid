package com.vapid.config;

import java.io.InputStream;
import java.util.Properties;

public class ConfigLoader {

    private static final Properties properties = new Properties();
    private static boolean isLoaded = false;

    // Static block to load the properties the first time this class is called
    static {
        try (InputStream input = Thread.currentThread().getContextClassLoader().getResourceAsStream("vapid.properties")) {
            if (input == null) {
                System.err.println("[CONFIG] Unable to find vapid.properties in the classpath!");
            } else {
                properties.load(input);
                isLoaded = true;
                System.out.println("[CONFIG] Successfully loaded vapid.properties");
            }
        } catch (Exception ex) {
            System.err.println("[CONFIG] Error loading properties: " + ex.getMessage());
        }
    }

    public static String get(String key) {
        if (!isLoaded) {
            throw new IllegalStateException("Properties not loaded. Check vapid.properties file.");
        }
        return properties.getProperty(key);
    }
}