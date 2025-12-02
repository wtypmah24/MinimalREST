package utils;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;

public class PropsUtils {
    private static final HashMap<String, String> map = new HashMap<>();

    static {
        String resourceName = "/Users/taras/IdeaProjects/MinimalREST/src/main/resources/resource-app.properties";
        try (BufferedReader reader = new BufferedReader(new FileReader(resourceName))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();

                if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) {
                    continue;
                }

                int delimPos = Math.max(line.indexOf('='), line.indexOf(':'));
                if (delimPos == -1) {
                    continue;
                }

                String key = line.substring(0, delimPos).trim();
                String value = line.substring(delimPos + 1).trim();

                map.put(key, value);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static String get(String key) {
        return map.get(key);
    }

    public static String get(String key, String defaultValue) {
        return map.getOrDefault(key, defaultValue);
    }
}
