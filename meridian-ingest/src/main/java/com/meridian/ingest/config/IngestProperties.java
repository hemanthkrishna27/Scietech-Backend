package com.meridian.ingest.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "meridian")
public class IngestProperties {

  private long pollDelayMs = 1_800_000L;
  private long initialDelayMs = 15_000L;
  private int maxItemsPerFeed = 8;
  private Gemini gemini = new Gemini();
  private Firebase firebase = new Firebase();
  private List<Feed> feeds = new ArrayList<>();

  public long getPollDelayMs() {
    return pollDelayMs;
  }

  public void setPollDelayMs(long pollDelayMs) {
    this.pollDelayMs = pollDelayMs;
  }

  public long getInitialDelayMs() {
    return initialDelayMs;
  }

  public void setInitialDelayMs(long initialDelayMs) {
    this.initialDelayMs = initialDelayMs;
  }

  public int getMaxItemsPerFeed() {
    return maxItemsPerFeed;
  }

  public void setMaxItemsPerFeed(int maxItemsPerFeed) {
    this.maxItemsPerFeed = maxItemsPerFeed;
  }

  public Gemini getGemini() {
    return gemini;
  }

  public void setGemini(Gemini gemini) {
    this.gemini = gemini;
  }

  public Firebase getFirebase() {
    return firebase;
  }

  public void setFirebase(Firebase firebase) {
    this.firebase = firebase;
  }

  public List<Feed> getFeeds() {
    return feeds;
  }

  public void setFeeds(List<Feed> feeds) {
    this.feeds = feeds;
  }

  public static class Gemini {
    private String apiKey = "";
    private String model = "gemini-3.1-flash-lite";

    public String getApiKey() {
      return apiKey;
    }

    public void setApiKey(String apiKey) {
      this.apiKey = apiKey;
    }

    public String getModel() {
      return model;
    }

    public void setModel(String model) {
      this.model = model;
    }
  }

  public static class Firebase {
    private String credentials = "";
    private String projectId = "";

    public String getCredentials() {
      return credentials;
    }

    public void setCredentials(String credentials) {
      this.credentials = credentials;
    }

    public String getProjectId() {
      return projectId;
    }

    public void setProjectId(String projectId) {
      this.projectId = projectId;
    }
  }

  public static class Feed {
    private String desk;
    private String subcategory;
    private String source;
    private String url;

    public String getDesk() {
      return desk;
    }

    public void setDesk(String desk) {
      this.desk = desk;
    }

    public String getSubcategory() {
      return subcategory;
    }

    public void setSubcategory(String subcategory) {
      this.subcategory = subcategory;
    }

    public String getSource() {
      return source;
    }

    public void setSource(String source) {
      this.source = source;
    }

    public String getUrl() {
      return url;
    }

    public void setUrl(String url) {
      this.url = url;
    }
  }
}
