package com.scamcheck.check;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Splits text the same way ml/text.py does. Change both together. */
final class Tokenizer {

    private static final Pattern URL = Pattern.compile(
            "(?:https?://|www\\.)\\S+|\\b[a-z0-9-]+(?:\\.[a-z0-9-]+)*\\.[a-z]{2,}/\\S*");
    private static final Pattern DIGITS = Pattern.compile("[0-9]+");
    private static final Pattern TOKEN = Pattern.compile("[a-z0-9\\u0900-\\u097f]+");

    private Tokenizer() {
    }

    static List<Word> words(String text) {
        String s = lower(text);
        List<Word> words = new ArrayList<>();
        Matcher url = URL.matcher(s);
        int from = 0;
        while (url.find()) {
            addWords(s, from, url.start(), words);
            words.add(new Word("urltoken", url.start(), url.end()));
            from = url.end();
        }
        addWords(s, from, s.length(), words);
        return words;
    }

    private static void addWords(String s, int from, int to, List<Word> words) {
        Matcher m = TOKEN.matcher(s).region(from, to);
        while (m.find()) {
            words.add(new Word(DIGITS.matcher(m.group()).replaceAll("0"), m.start(), m.end()));
        }
    }

    // String.toLowerCase can change the length for a few letters, which would shift the positions
    private static String lower(String text) {
        char[] c = text.toCharArray();
        for (int i = 0; i < c.length; i++) {
            c[i] = Character.toLowerCase(c[i]);
        }
        return new String(c);
    }
}
