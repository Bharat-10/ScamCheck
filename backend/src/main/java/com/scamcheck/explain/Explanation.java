package com.scamcheck.explain;

/** source is "ai" when Groq wrote it, "basic" when we fell back to fixed text. */
public record Explanation(String text, String source) {
}
