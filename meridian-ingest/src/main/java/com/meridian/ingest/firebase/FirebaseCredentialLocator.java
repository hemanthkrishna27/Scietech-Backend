package com.meridian.ingest.firebase;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

@Component
public class FirebaseCredentialLocator {

  private static final String[] PATTERNS = {
          "classpath*:**/*-firebase-adminsdk-*.json",
          "classpath*:**/*firebase-adminsdk*.json"
  };

  private final ResourceLoader resourceLoader;

  public FirebaseCredentialLocator(ResourceLoader resourceLoader) {
    this.resourceLoader = resourceLoader;
  }

  public DiscoveredCredential find() {
    PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver(resourceLoader);
    for (String pattern : PATTERNS) {
      try {
        Resource[] found = resolver.getResources(pattern);
        for (Resource resource : found) {
          if (resource.exists() && resource.isReadable()) {
            return new DiscoveredCredential(resource.getDescription(), resource);
          }
        }
      } catch (IOException ignored) {
        // This pattern matched nothing on the classpath.
      }
    }
    return null;
  }

  public record DiscoveredCredential(String description, Resource resource) {
    public InputStream open() throws IOException {
      return resource.getInputStream();
    }
  }
}
