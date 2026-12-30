package com.meridian.ingest.rss;

import com.rometools.rome.feed.synd.SyndEnclosure;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.jdom2.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RssClient {

  private static final Logger log = LoggerFactory.getLogger(RssClient.class);

  private static final Pattern OG_IMAGE = Pattern.compile(
          "property=[\"']og:image[\"'][^>]*content=[\"']([^\"']+)[\"']",
          Pattern.CASE_INSENSITIVE
  );
  private static final Pattern OG_IMAGE_REVERSED = Pattern.compile(
          "content=[\"']([^\"']+)[\"'][^>]*property=[\"']og:image[\"']",
          Pattern.CASE_INSENSITIVE
  );

  private final RestClient http;
  private final HttpClient pages = HttpClient.newBuilder()
          .connectTimeout(Duration.ofSeconds(6))
          .followRedirects(HttpClient.Redirect.NORMAL)
          .build();

  public RssClient(RestClient http) {
    this.http = http;
  }

  public List<RssItem> fetch(String url, int limit) {
    byte[] body = http.get()
            .uri(url)
            .header(HttpHeaders.USER_AGENT, "MeridianIngest/1.0")
            .header(HttpHeaders.ACCEPT, "application/rss+xml, application/xml, text/xml")
            .retrieve()
            .body(byte[].class);
    if (body == null || body.length == 0) {
      return List.of();
    }
    try (var reader = new XmlReader(new ByteArrayInputStream(body), true, StandardCharsets.UTF_8.name())) {
      SyndFeed feed = new SyndFeedInput().build(reader);
      List<RssItem> items = new ArrayList<>();
      for (SyndEntry entry : feed.getEntries()) {
        if (items.size() >= limit) {
          break;
        }
        String link = entry.getLink();
        String title = StoryText.plain(entry.getTitle());
        if (link == null || link.isBlank() || title.isBlank()) {
          continue;
        }
        String html = entry.getDescription() == null ? "" : entry.getDescription().getValue();
        Date when = entry.getPublishedDate() != null ? entry.getPublishedDate() : entry.getUpdatedDate();
        items.add(new RssItem(
                title,
                link.trim(),
                StoryText.plain(html),
                imageOf(entry, html),
                entry.getAuthor(),
                when == null ? Instant.now() : when.toInstant()
        ));
      }
      return items;
    } catch (Exception error) {
      log.warn("Could not read feed {}: {}", url, error.toString());
      return List.of();
    }
  }

  private static String imageOf(SyndEntry entry, String html) {
    if (entry.getEnclosures() != null) {
      for (SyndEnclosure enclosure : entry.getEnclosures()) {
        String type = enclosure.getType() == null ? "" : enclosure.getType();
        if (enclosure.getUrl() != null && (type.isBlank() || type.startsWith("image"))) {
          return enclosure.getUrl();
        }
      }
    }
    for (Object foreign : entry.getForeignMarkup()) {
      if (foreign instanceof Element element) {
        String name = element.getName();
        if ("content".equals(name) || "thumbnail".equals(name)) {
          String url = element.getAttributeValue("url");
          if (url != null && !url.isBlank()) {
            return url;
          }
        }
      }
    }
    return StoryText.firstImage(html);
  }

  public String pageImage(String pageUrl) {
    try {
      HttpRequest request = HttpRequest.newBuilder(URI.create(pageUrl))
              .timeout(Duration.ofSeconds(8))
              .header(HttpHeaders.USER_AGENT, "Mozilla/5.0")
              .header(HttpHeaders.ACCEPT, "text/html")
              .GET()
              .build();
      HttpResponse<String> response = pages.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() >= 400 || response.body() == null) {
        return null;
      }
      Matcher matcher = OG_IMAGE.matcher(response.body());
      if (!matcher.find()) {
        matcher = OG_IMAGE_REVERSED.matcher(response.body());
        if (!matcher.find()) {
          return null;
        }
      }
      return absolute(pageUrl, matcher.group(1));
    } catch (Exception error) {
      log.info("No page image for {}: {}", pageUrl, error.toString());
      return null;
    }
  }

  private static String absolute(String pageUrl, String image) {
    if (image == null || image.isBlank()) {
      return null;
    }
    String value = image.trim();
    if (value.startsWith("//")) {
      value = "https:" + value;
    } else if (value.startsWith("/")) {
      URI page = URI.create(pageUrl);
      value = page.getScheme() + "://" + page.getHost() + value;
    }
    return value.startsWith("http") ? value : null;
  }
}
