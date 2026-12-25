package com.scamcheck.check;

/** One warning sign, with where it sits in the message so the page can highlight it. */
public record Finding(String id, String title, String why, double weight, int start, int end) {
}
