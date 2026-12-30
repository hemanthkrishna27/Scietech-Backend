package com.meridian.ingest.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DotenvPostProcessorTest {

  @Test
  void readsKeysAndIgnoresComments() {
    var values = DotenvPostProcessor.parse("""
        # local secrets
        export GEMINI_API_KEY=abc
        GOOGLE_APPLICATION_CREDENTIALS="/keys/firebase.json"
        FIREBASE_PROJECT_ID='meridian-desk'
        """);
    assertEquals("abc", values.get("GEMINI_API_KEY"));
    assertEquals("/keys/firebase.json", values.get("GOOGLE_APPLICATION_CREDENTIALS"));
    assertEquals("meridian-desk", values.get("FIREBASE_PROJECT_ID"));
  }
}
