package com.scamcheck.check;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/** Logistic regression over TF-IDF. Trained in Python, scored here. */
public class ScamClassifier {

    private record Term(double idf, double weight) {
    }

    private static final double MIN_PUSH = 0.25;

    // these can push the score too, but showing them tells the reader nothing
    private static final Set<String> SMALL_WORDS = Set.of("0", "a", "an", "the", "to", "of", "in", "on", "at", "is", "are",
            "be", "it", "and", "or", "for", "from", "by", "with", "your", "you", "we", "our", "this", "that", "has",
            "have", "will", "been", "was", "would", "as", "i", "me", "my", "us", "ka", "ke", "ki", "ko", "se", "hai", "aur",
            "ho", "का", "के", "की", "को", "से", "है", "हैं", "में", "पर", "और", "यह");

    private final Map<String, Term> terms = new HashMap<>();
    private final double intercept;
    private final double cut;

    public ScamClassifier(InputStream model) throws IOException {
        try (var in = new BufferedReader(new InputStreamReader(model, StandardCharsets.UTF_8))) {
            String[] first = in.readLine().split("\t");
            intercept = Double.parseDouble(first[0]);
            cut = Double.parseDouble(first[1]);
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.split("\t");
                terms.put(p[0], new Term(Double.parseDouble(p[1]), Double.parseDouble(p[2])));
            }
        }
    }

    public static ScamClassifier load() {
        try (InputStream in = ScamClassifier.class.getResourceAsStream("/model.tsv")) {
            if (in == null) {
                throw new IllegalStateException("model.tsv not found, run ml/train.py");
            }
            return new ScamClassifier(in);
        } catch (IOException e) {
            throw new IllegalStateException("could not read model.tsv", e);
        }
    }

    /** Above this the classifier calls it a scam. Set so about 1% of normal messages cross it. */
    public double cut() {
        return cut;
    }

    /** Probability from 0 to 1 that the message is a scam. */
    public double score(String text) {
        double sum = intercept;
        for (double push : pushes(Tokenizer.words(text)).values()) {
            sum += push;
        }
        return 1 / (1 + Math.exp(-sum));
    }

    /** The words that pushed the score up the most, in message order. A pair's push is shared by its two words. */
    public List<Word> topWords(String text, int limit) {
        List<Word> words = Tokenizer.words(text);
        Map<String, Double> pushes = pushes(words);
        double[] push = new double[words.size()];
        for (int i = 0; i < push.length; i++) {
            push[i] += pushes.getOrDefault(words.get(i).text(), 0.0);
            if (i + 1 < push.length) {
                double half = pushes.getOrDefault(pair(words, i), 0.0) / 2;
                push[i] += half;
                push[i + 1] += half;
            }
        }
        Set<String> seen = new HashSet<>();
        return IntStream.range(0, push.length).boxed()
                .filter(i -> push[i] >= MIN_PUSH && !SMALL_WORDS.contains(words.get(i).text()))
                .sorted(Comparator.comparingDouble((Integer i) -> -push[i]))
                .filter(i -> seen.add(words.get(i).text()))
                .limit(limit)
                .sorted()
                .map(words::get)
                .toList();
    }

    /** How much each known word or pair adds to the score before it becomes a probability. */
    private Map<String, Double> pushes(List<Word> words) {
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < words.size(); i++) {
            count(words.get(i).text(), counts);
            if (i + 1 < words.size()) {
                count(pair(words, i), counts);
            }
        }
        Map<String, Double> pushes = new HashMap<>();
        double squares = 0;
        for (var e : counts.entrySet()) {
            Term term = terms.get(e.getKey());
            double tfidf = (1 + Math.log(e.getValue())) * term.idf();
            pushes.put(e.getKey(), tfidf * term.weight());
            squares += tfidf * tfidf;
        }
        double length = Math.sqrt(squares);
        pushes.replaceAll((term, push) -> push / length);
        return pushes;
    }

    private void count(String term, Map<String, Integer> counts) {
        if (terms.containsKey(term)) {
            counts.merge(term, 1, Integer::sum);
        }
    }

    private static String pair(List<Word> words, int i) {
        return words.get(i).text() + " " + words.get(i + 1).text();
    }
}
