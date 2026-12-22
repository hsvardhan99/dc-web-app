package com.Utils;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Objects;
import java.util.Properties;

import org.jspecify.annotations.NonNull;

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

    public static @NonNull String getProperty(String key) {

        String value = properties.getProperty(key);

        if (value == null) {

            throw new RuntimeException(
                    "Property '" + key
                    + "' was not found in config.properties"
            );
        }

        // String methods carry no null annotations, so the result is checked
        return Objects.requireNonNull(value.trim());
    }

    // Like getProperty, but returns the default when the key is missing
    public static @NonNull String getProperty(String key, @NonNull String defaultValue) {

        String value = properties.getProperty(key);

        return value == null ? defaultValue : Objects.requireNonNull(value.trim());
    }

    // The app address from "url" with "/home" swapped for the given path,
    // e.g. getPageUrl("/sessions")
    public static @NonNull String getPageUrl(String path) {

        return Objects.requireNonNull(getProperty("url").replace("/home", path));
    }
}
