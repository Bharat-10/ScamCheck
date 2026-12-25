package com.scamcheck.check;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Puts the rules, link checks and classifier together into one score. */
public class ScamChecker {

    static final int SUSPICIOUS_FROM = 35;
    static final int SCAM_FROM = 65;

    private final RuleChecker rules;
    private final LinkChecker links;
    private final ScamClassifier classifier;

    public ScamChecker(RuleChecker rules, LinkChecker links, ScamClassifier classifier) {
        this.rules = rules;
        this.links = links;
        this.classifier = classifier;
    }

    public Verdict check(String text) {
        List<Finding> findings = new ArrayList<>(rules.check(text));
        findings.addAll(links.check(text));
        findings.sort(Comparator.comparingDouble(Finding::weight).reversed());

        // each sign removes part of the remaining doubt: 0.6 and 0.5 give 0.8, not 1.1
        double doubt = 1;
        for (Finding f : findings) {
            doubt *= 1 - f.weight();
        }
        double model = classifier.score(text);
        doubt *= 1 - modelWeight(model);

        int score = (int) Math.round((1 - doubt) * 100);
        List<Word> words = model >= 0.5 ? classifier.topWords(text, 6) : List.of();
        return new Verdict(score, level(score), (int) Math.round(model * 100), findings, words);
    }

    // past its cut-off the classifier alone can say "suspicious", but never "scam"
    private double modelWeight(double p) {
        double cut = classifier.cut();
        return p < cut ? 0.34 * p / cut : 0.36 + 0.2 * (p - cut) / (1 - cut);
    }

    private static Level level(int score) {
        if (score >= SCAM_FROM) {
            return Level.SCAM;
        }
        return score >= SUSPICIOUS_FROM ? Level.SUSPICIOUS : Level.LOW;
    }
}
