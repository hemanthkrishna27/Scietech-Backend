package com.meridian.ingest.firebase;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import com.meridian.ingest.config.IngestProperties;
import com.meridian.ingest.firebase.FirebaseCredentialLocator.DiscoveredCredential;
import com.meridian.ingest.rss.RssItem;
import com.meridian.ingest.rss.StoryText;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ArticleStore {

  private static final Logger log = LoggerFactory.getLogger(ArticleStore.class);

  private final IngestProperties properties;
  private final FirebaseCredentialLocator credentials;
  private Firestore firestore;

  public ArticleStore(IngestProperties properties, FirebaseCredentialLocator credentials) {
    this.properties = properties;
    this.credentials = credentials;
  }

  public boolean configured() {
    return credentials.find() != null;
  }

  public boolean exists(String url) {
    Firestore db = database();
    if (db == null) {
      return false;
    }
    try {
      return db.collection("articles").document(documentId(url)).get().get().exists();
    } catch (Exception error) {
      log.warn("Firestore read failed for {}: {}", url, error.toString());
      return false;
    }
  }

  public boolean patchImage(String url, String imageUrl) {
    if (imageUrl == null || !imageUrl.startsWith("http")) {
      return false;
    }
    Firestore db = database();
    if (db == null) {
      return false;
    }
    try {
      var ref = db.collection("articles").document(documentId(url));
      var snap = ref.get().get();
      if (!snap.exists()) {
        return false;
      }
      Object current = snap.get("imageUrl");
      if (current instanceof String existing && existing.startsWith("http")) {
        return false;
      }
      ref.update("imageUrl", imageUrl).get();
      log.info("Added image for {}", url);
      return true;
    } catch (Exception error) {
      log.warn("Image update failed for {}: {}", url, error.toString());
      return false;
    }
  }

  public boolean save(IngestProperties.Feed feed, RssItem item, String title, String summary) {
    Firestore db = database();
    if (db == null) {
      return false;
    }
    String id = documentId(item.url());
    try {
      var ref = db.collection("articles").document(id);
      if (ref.get().get().exists()) {
        return false;
      }
      String brief = StoryText.clampWords(summary, 60);
      String headline = StoryText.clampWords(title, 18);
      Map<String, Object> data = new LinkedHashMap<>();
      data.put("title", headline);
      data.put("summary", brief);
      data.put("body", brief);
      data.put("category", feed.getDesk().toLowerCase());
      data.put("subcategory", feed.getSubcategory());
      data.put("source", feed.getSource());
      data.put("url", item.url());
      data.put("publishedAt", Date.from(item.publishedAt() == null ? Instant.now() : item.publishedAt()));
      data.put("featured", false);
      if (item.imageUrl() != null && item.imageUrl().startsWith("http")) {
        data.put("imageUrl", item.imageUrl());
      }
      if (item.author() != null && !item.author().isBlank()) {
        data.put("author", item.author().trim());
      }
      ref.set(data).get();
      return true;
    } catch (Exception error) {
      log.warn("Firestore write failed for {}: {}", item.url(), error.toString());
      return false;
    }
  }

  private synchronized Firestore database() {
    if (firestore != null) {
      return firestore;
    }
    DiscoveredCredential discovered = credentials.find();
    if (discovered == null) {
      return null;
    }
    try (InputStream input = discovered.open()) {
      FirebaseOptions.Builder options = FirebaseOptions.builder().setCredentials(GoogleCredentials.fromStream(input));
      String project = properties.getFirebase().getProjectId();
      if (project != null && !project.isBlank()) {
        options.setProjectId(project);
      }
      if (FirebaseApp.getApps().isEmpty()) {
        FirebaseApp.initializeApp(options.build());
      }
      firestore = FirestoreClient.getFirestore();
      log.info("Firebase credentials loaded from {}", discovered.description());
      return firestore;
    } catch (IOException error) {
      log.warn("Firebase credentials could not be read: {}", error.toString());
      return null;
    }
  }

  static String documentId(String url) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(url.trim().getBytes());
      StringBuilder hex = new StringBuilder("rss_");
      for (int i = 0; i < 12; i++) {
        hex.append(String.format("%02x", digest[i]));
      }
      return hex.toString();
    } catch (Exception error) {
      return "rss_" + Integer.toHexString(url.hashCode());
    }
  }
}
