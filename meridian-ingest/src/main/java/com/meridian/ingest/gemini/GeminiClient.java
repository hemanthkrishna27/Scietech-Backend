package com.meridian.ingest.gemini;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meridian.ingest.config.IngestProperties;
import com.meridian.ingest.rss.RssItem;
import com.meridian.ingest.rss.StoryText;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GeminiClient {

  private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

  private final RestClient http;
  private final IngestProperties properties;
  private final ObjectMapper json;

  public GeminiClient(RestClient http, IngestProperties properties, ObjectMapper json) {
    this.http = http;
    this.properties = properties;
    this.json = json;
  }

  public boolean configured() {
    return !apiKey().isBlank();
  }

  private String apiKey() {
    String configured = properties.getGemini().getApiKey();
    return configured == null ? "" : configured.trim();
  }

  public Optional<RephrasedStory> rephrase(RssItem item) {
    if (!configured()) {
      return Optional.empty();
    }
    String source = item.description().isBlank() ? item.title() : item.description();
    String prompt = """
        Rewrite this news item for a mobile science and technology briefing.
        Return only JSON with keys "title" and "summary".
        title: one factual headline, at most 14 words, no clickbait.
        summary: one paragraph of 40 to 60 words. Never exceed 60 words. Never use fewer than 20 words.
        Keep only facts present in the source. Do not invent numbers, quotes, or names.
        No markdown.

        Headline: %s
        Text: %s
        """.formatted(item.title(), StoryText.clampWords(source, 400));
    Map<String, Object> body = Map.of(
            "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
            "generationConfig", Map.of(
                    "temperature", 0.3,
                    "responseMimeType", "application/json"
            )
    );
    String model = properties.getGemini().getModel();
    String key = apiKey();
    try {
      String raw = http.post()
              .uri("https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={key}", model, key)
              .body(body)
              .retrieve()
              .body(String.class);
      return parse(raw);
    } catch (Exception error) {
      log.warn("Gemini failed for {}: {}", item.url(), error.toString());
      return Optional.empty();
    }
  }

  Optional<RephrasedStory> parse(String raw) {
    if (raw == null || raw.isBlank()) {
      return Optional.empty();
    }
    try {
      JsonNode root = json.readTree(raw);
      String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
      text = text.trim();
      if (text.startsWith("```")) {
        text = text.replaceFirst("^```(?:json)?", "").replaceFirst("```$", "").trim();
      }
      JsonNode story = json.readTree(text);
      String title = StoryText.plain(story.path("title").asText(""));
      String summary = StoryText.clampWords(story.path("summary").asText(""), 60);
      if (title.isBlank() || StoryText.words(summary) < 8) {
        return Optional.empty();
      }
      return Optional.of(new RephrasedStory(StoryText.clampWords(title, 18), summary));
    } catch (Exception error) {
      log.warn("Could not parse Gemini JSON: {}", error.toString());
      return Optional.empty();
    }
  }
}
