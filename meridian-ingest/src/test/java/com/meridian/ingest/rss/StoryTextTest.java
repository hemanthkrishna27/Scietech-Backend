package com.meridian.ingest.rss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StoryTextTest {

  @Test
  void stripsHtmlAndClampsToSixtyWords() {
    String html = "<p>One two three <b>four</b></p><p>five</p>";
    assertEquals("One two three four five", StoryText.plain(html));
    StringBuilder raw = new StringBuilder();
    for (int i = 1; i <= 80; i++) {
      if (i > 1) {
        raw.append(' ');
      }
      raw.append("w").append(i);
    }
    String clamped = StoryText.clampWords(raw.toString(), 60);
    assertEquals(60, StoryText.words(clamped));
    assertTrue(StoryText.firstImage("<img src=\"https://img.example/a.jpg\" alt=\"\">").startsWith("https://"));
  }
}
