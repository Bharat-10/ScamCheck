package com.scamcheck.check;

import java.util.List;

/** words are the ones that pushed the classifier up. Empty when it saw nothing wrong. */
public record Verdict(int score, Level level, int modelScore, List<Finding> findings, List<Word> words) {
}
