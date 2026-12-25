package com.scamcheck.check;

/** A word as the classifier sees it, with where it sits in the message. */
public record Word(String text, int start, int end) {
}
