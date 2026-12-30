package com.meridian.ingest.gemini;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.meridian.ingest.config.IngestProperties;
import com.meridian.ingest.rss.StoryText;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class GeminiClientTest {

  @Test
  void readsTitleAndClampsSummary() throws Exception {
    var mapper = new ObjectMapper();
    var client = new GeminiClient(RestClient.create(), new IngestProperties(), mapper);
    StringBuilder summary = new StringBuilder();
    for (int i = 1; i <= 70; i++) {
      if (i > 1) {
        summary.append(' ');
      }
      summary.append("word").append(i);
    }
    ObjectNode storyJson = mapper.createObjectNode();
    storyJson.put("title", "A shorter headline");
    storyJson.put("summary", summary.toString());
    ObjectNode part = mapper.createObjectNode();
    part.put("text", storyJson.toString());
    ObjectNode content = mapper.createObjectNode();
    content.putArray("parts").add(part);
    ObjectNode candidate = mapper.createObjectNode();
    candidate.set("content", content);
    ObjectNode root = mapper.createObjectNode();
    root.putArray("candidates").add(candidate);

    var story = client.parse(mapper.writeValueAsString(root)).orElseThrow();
    assertEquals("A shorter headline", story.title());
    assertEquals(60, StoryText.words(story.summary()));
    assertTrue(story.summary().startsWith("word1"));
  }
}