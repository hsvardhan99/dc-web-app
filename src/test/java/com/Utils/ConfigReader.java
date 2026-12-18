package com.Utils;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class ConfigReader {

    private static final Properties properties = new Properties();

    static {

        String configPath =
                System.getProperty("user.dir")
                + "/src/test/config.properties";

        try (FileInputStream file =
                     new FileInputStream(configPath)) {

            properties.load(file);

            System.out.println(
                    "Config loaded successfully from: "
                    + configPath
            );

        } catch (IOException e) {

            throw new RuntimeException(
                    "Unable to load config.properties from: "
                    + configPath,
                    e
            );
        }
    }

    public static String getProperty(String key) {

        String value = properties.getProperty(key);

        if (value == null) {

            throw new RuntimeException(
                    "Property '" + key
                    + "' was not found in config.properties"
            );
        }

        return value.trim();
    }

    // Like getProperty, but returns the default when the key is missing
    public static String getProperty(String key, String defaultValue) {

        String value = properties.getProperty(key);

        return value == null ? defaultValue : value.trim();
    }
}
