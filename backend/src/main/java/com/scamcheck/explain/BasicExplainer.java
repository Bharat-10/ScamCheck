package com.scamcheck.explain;

import com.scamcheck.check.Finding;
import com.scamcheck.check.Level;
import com.scamcheck.check.Verdict;

/** Fixed text, used when Groq is off or fails. */
final class BasicExplainer {

    private BasicExplainer() {
    }

    static Explanation explain(Verdict verdict, String language) {
        boolean hindi = "hi".equals(language);
        if (verdict.level() == Level.LOW) {
            return basic(hindi
                    ? "हमें इसमें धोखे का कोई साफ निशान नहीं मिला। फिर भी भेजने वाले को पहचानकर ही आगे बढ़ें।"
                    : "We found no clear scam signs here. Still, make sure you know who sent it.");
        }
        String start = verdict.level() == Level.SCAM
                ? (hindi ? "यह संदेश धोखाधड़ी जैसा लगता है।" : "This message looks like a scam.")
                : (hindi ? "इस संदेश में कुछ बातें शक वाली हैं।" : "Some things in this message look suspicious.");
        if (hindi || verdict.findings().isEmpty()) {
            return basic(start);
        }
        Finding top = verdict.findings().get(0);
        return basic(start + " " + top.why());
    }

    private static Explanation basic(String text) {
        return new Explanation(text, "basic");
    }
}
