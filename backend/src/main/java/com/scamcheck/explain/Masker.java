package com.scamcheck.explain;

import java.util.regex.Pattern;

/** Hides personal details before a message leaves our server. */
public final class Masker {

    private static final Pattern EMAIL_OR_UPI = Pattern.compile("[\\w.+-]+@[\\w.-]+");
    // phone, account, card and Aadhaar numbers, with or without gaps
    private static final Pattern LONG_NUMBER = Pattern.compile("\\+?\\d(?:[ -]?\\d){7,}");

    private Masker() {
    }

    public static String mask(String text) {
        String s = EMAIL_OR_UPI.matcher(text).replaceAll("[id hidden]");
        return LONG_NUMBER.matcher(s).replaceAll("[number hidden]");
    }
}
