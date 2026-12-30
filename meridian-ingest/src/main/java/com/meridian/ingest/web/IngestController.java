package com.meridian.ingest.web;

import com.meridian.ingest.firebase.ArticleStore;
import com.meridian.ingest.gemini.GeminiClient;
import com.meridian.ingest.job.FeedPoller;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class IngestController {

  private final FeedPoller poller;
  private final GeminiClient gemini;
  private final ArticleStore store;

  public IngestController(FeedPoller poller, GeminiClient gemini, ArticleStore store) {
    this.poller = poller;
    this.gemini = gemini;
    this.store = store;
  }

  @GetMapping("/health")
  public Map<String, Object> health() {
    return Map.of(
        "status", "ok",
        "gemini", gemini.configured(),
        "firebase", store.configured()
    );
  }

  @PostMapping("/ingest/run")
  public FeedPoller.PollResult run() {
    return poller.poll();
  }
}
