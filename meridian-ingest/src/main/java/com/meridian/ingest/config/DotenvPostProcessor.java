package com.meridian.ingest.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Loads a local {@code .env} file into the environment. Real process
 * environment variables stay first and are never overwritten.
 */
public class DotenvPostProcessor implements EnvironmentPostProcessor, Ordered {

  @Override
  public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
    Map<String, Object> values = new LinkedHashMap<>();
    for (Path path : List.of(Path.of(".env"), Path.of("meridian-ingest", ".env"))) {
      if (!Files.isRegularFile(path)) {
        continue;
      }
      try {
        values.putAll(parse(Files.readString(path)));
      } catch (IOException ignored) {
        // A missing or unreadable file just leaves the process environment in charge.
      }
    }
    if (!values.isEmpty()) {
      environment.getPropertySources().addLast(new MapPropertySource("dotenv", values));
    }
  }

  static Map<String, String> parse(String content) {
    Map<String, String> values = new LinkedHashMap<>();
    for (String raw : content.split("\\R")) {
      String line = raw.trim();
      if (line.isEmpty() || line.startsWith("#")) {
        continue;
      }
      if (line.startsWith("export ")) {
        line = line.substring("export ".length()).trim();
      }
      int split = line.indexOf('=');
      if (split <= 0) {
        continue;
      }
      String key = line.substring(0, split).trim();
      String value = line.substring(split + 1).trim();
      if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
        value = value.substring(1, value.length() - 1);
      }
      if (!key.isEmpty()) {
        values.put(key, value);
      }
    }
    return values;
  }

  @Override
  public int getOrder() {
    return Ordered.LOWEST_PRECEDENCE;
  }
}
