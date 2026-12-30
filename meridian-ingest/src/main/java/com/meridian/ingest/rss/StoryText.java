package com.meridian.ingest.rss;

import java.util.Arrays;
import java.util.regex.Pattern;

public final class StoryText {

  private static final Pattern TAGS = Pattern.compile("<[^>]+>");
  private static final Pattern SPACE = Pattern.compile("\\s+");
  private static final Pattern IMG = Pattern.compile("<img[^>]+src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE);

  private StoryText() {}

  public static String plain(String html) {
    if (html == null || html.isBlank()) {
      return "";
    }
    String text = html.replaceAll("(?i)<br\\s*/?>", " ").replaceAll("(?i)</p>", " ");
    text = TAGS.matcher(text).replaceAll(" ");
    text = text
        .replace("&" + "amp;", "&")
        .replace("&" + "quot;", "\"")
        .replace("&" + "#39;", "'")
        .replace("&" + "nbsp;", " ")
        .replace("&" + "lt;", "<")
        .replace("&" + "gt;", ">");
    return SPACE.matcher(text).replaceAll(" ").trim();
  }

  public static String firstImage(String html) {
    if (html == null) {
      return null;
    }
    var matcher = IMG.matcher(html);
    return matcher.find() ? matcher.group(1) : null;
  }

  public static int words(String text) {
    if (text == null || text.isBlank()) {
      return 0;
    }
    return (int) Arrays.stream(SPACE.split(text.trim())).filter(word -> !word.isBlank()).count();
  }

  public static String clampWords(String text, int maxWords) {
    String cleaned = plain(text);
    if (cleaned.isEmpty()) {
      return "";
    }
    String[] parts = SPACE.split(cleaned);
    if (parts.length <= maxWords) {
      return cleaned;
    }
    return String.join(" ", Arrays.copyOf(parts, maxWords));
  }
}
