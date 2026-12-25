package com.scamcheck.check;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Checks how links are written. It never opens them. */
public class LinkChecker {

    private static final Pattern LINK = Pattern.compile(
            "(?:https?://|www\\.)[^\\s<>\"']+|\\b[a-z0-9-]+(?:\\.[a-z0-9-]+)*\\.[a-z]{2,}/[^\\s<>\"']*",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern IP = Pattern.compile("\\d{1,3}(?:\\.\\d{1,3}){3}");

    private static final Set<String> SHORTENERS = Set.of(
            "bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "cutt.ly", "rb.gy", "shorturl.at", "ow.ly", "tiny.cc");
    private static final Set<String> RISKY_ENDINGS = Set.of(
            "xyz", "top", "club", "online", "site", "icu", "live", "info", "help", "shop", "click", "buzz", "vip", "loan", "work");

    // name that appears in a fake link -> the real sites
    private static final Map<String, List<String>> BRANDS = Map.ofEntries(
            Map.entry("sbi", List.of("sbi.co.in", "sbi.bank.in", "onlinesbi.sbi", "bank.sbi", "sbicard.com")),
            Map.entry("hdfc", List.of("hdfcbank.com", "hdfc.bank.in")),
            Map.entry("icici", List.of("icicibank.com", "icici.bank.in")),
            Map.entry("axis", List.of("axisbank.com", "axis.bank.in")),
            Map.entry("paytm", List.of("paytm.com")),
            Map.entry("phonepe", List.of("phonepe.com")),
            Map.entry("amazon", List.of("amazon.in", "amazon.com")),
            Map.entry("flipkart", List.of("flipkart.com")),
            Map.entry("netflix", List.of("netflix.com")),
            Map.entry("indiapost", List.of("indiapost.gov.in")),
            Map.entry("echallan", List.of("echallan.parivahan.gov.in")),
            Map.entry("parivahan", List.of("parivahan.gov.in")),
            Map.entry("incometax", List.of("incometax.gov.in")),
            Map.entry("irctc", List.of("irctc.co.in")),
            Map.entry("uidai", List.of("uidai.gov.in")),
            Map.entry("aadhaar", List.of("uidai.gov.in")));

    public List<Finding> check(String text) {
        List<Finding> found = new ArrayList<>();
        Matcher m = LINK.matcher(text);
        while (m.find()) {
            String host = host(m.group());
            Finding f = judge(host, m.start(), m.end());
            if (f != null) {
                found.add(f);
            }
        }
        return found;
    }

    private static Finding judge(String host, int start, int end) {
        for (var brand : BRANDS.entrySet()) {
            if (hasWord(host, brand.getKey()) && brand.getValue().stream().noneMatch(real -> belongsTo(host, real))) {
                return new Finding("fake_link", "Fake website link",
                        "It uses the name \"" + brand.getKey() + "\" but the real site is " + brand.getValue().get(0) + ".",
                        0.7, start, end);
            }
        }
        if (IP.matcher(host).matches() || host.contains("xn--")) {
            return new Finding("odd_link", "Hidden website address",
                    "Real companies do not use links like this.", 0.6, start, end);
        }
        if (SHORTENERS.contains(host)) {
            return new Finding("short_link", "Shortened link",
                    "It hides which website will open.", 0.25, start, end);
        }
        if (RISKY_ENDINGS.contains(host.substring(host.lastIndexOf('.') + 1))) {
            return new Finding("risky_link", "Unusual website ending",
                    "Cheap endings like this are often used for scam sites.", 0.4, start, end);
        }
        return null;
    }

    static String host(String link) {
        String s = link.toLowerCase(Locale.ROOT).replaceFirst("^https?://", "");
        s = s.split("[/?#]", 2)[0];
        s = s.substring(s.lastIndexOf('@') + 1); // http://sbi.co.in@evil.com really opens evil.com
        s = s.replaceFirst(":\\d+$", "").replaceFirst("^www\\.", "");
        return s.replaceFirst("[.,!)]+$", "");
    }

    private static boolean belongsTo(String host, String real) {
        return host.equals(real) || host.endsWith("." + real);
    }

    // short names must be a whole word, so "sbi" does not match "newsbits"
    private static boolean hasWord(String host, String name) {
        return name.length() > 4 ? host.contains(name) : List.of(host.split("[.-]")).contains(name);
    }
}
