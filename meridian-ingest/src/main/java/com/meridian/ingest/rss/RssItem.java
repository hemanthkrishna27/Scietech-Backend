package com.meridian.ingest.rss;

import java.time.Instant;

public record RssItem(
    String title,
    String url,
    String description,
    String imageUrl,
    String author,
    Instant publishedAt
) {}
