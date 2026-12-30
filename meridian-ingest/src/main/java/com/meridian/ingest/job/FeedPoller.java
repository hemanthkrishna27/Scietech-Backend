package com.meridian.ingest.job;

import com.meridian.ingest.config.IngestProperties;
import com.meridian.ingest.firebase.ArticleStore;
import com.meridian.ingest.gemini.GeminiClient;
import com.meridian.ingest.rss.RssClient;
import com.meridian.ingest.rss.RssItem;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class FeedPoller {

  private static final Logger log = LoggerFactory.getLogger(FeedPoller.class);

  private final IngestProperties properties;
  private final RssClient rss;
  private final GeminiClient gemini;
  private final ArticleStore store;

  public FeedPoller(IngestProperties properties, RssClient rss, GeminiClient gemini, ArticleStore store) {
    this.properties = properties;
    this.rss = rss;
    this.gemini = gemini;
    this.store = store;
  }

  @Scheduled(
          fixedDelayString = "${meridian.poll-delay-ms:1800000}",
          initialDelayString = "${meridian.initial-delay-ms:15000}"
  )
  public PollResult poll() {
    if (!gemini.configured() || !store.configured()) {
      if (!gemini.configured()) {
        log.warn("GEMINI_API_KEY is empty. Add it to .env next to the project, or export it. Working directory: {}", Path.of("").toAbsolutePath());
      }
      if (!store.configured()) {
        log.warn("No *-firebase-adminsdk-*.json file was found on the classpath. Put it in src/main/resources.");
      }
      return new PollResult(0, 0, 0);
    }
    int seen = 0;
    int written = 0;
    int failed = 0;
    for (IngestProperties.Feed feed : properties.getFeeds()) {
      for (RssItem item : rss.fetch(feed.getUrl(), properties.getMaxItemsPerFeed())) {
        seen++;
        if (item.imageUrl() == null || item.imageUrl().isBlank()) {
          String image = rss.pageImage(item.url());
          if (image != null) {
            item = new RssItem(item.title(), item.url(), item.description(), image, item.author(), item.publishedAt());
          }
        }
        if (store.exists(item.url())) {
          if (item.imageUrl() != null) {
            store.patchImage(item.url(), item.imageUrl());
          }
          continue;
        }
        var rewritten = gemini.rephrase(item);
        if (rewritten.isEmpty()) {
          failed++;
          continue;
        }
        boolean saved = store.save(feed, item, rewritten.get().title(), rewritten.get().summary());
        if (saved) {
          written++;
          log.info("Published source={} title={}", feed.getSource(), rewritten.get().title());
        }
      }
    }
    log.info("Poll finished. seen={} written={} skippedOrFailed={}", seen, written, failed);
    return new PollResult(seen, written, failed);
  }

  public record PollResult(int seen, int written, int failed) {}
}
