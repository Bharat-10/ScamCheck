package com.scamcheck.check;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScamCheckerTest {

    private final ScamClassifier classifier = ScamClassifier.load();
    private final ScamChecker checker = new ScamChecker(new RuleChecker(), new LinkChecker(), classifier);

    @ParameterizedTest
    @ValueSource(strings = {
            "Dear customer your SBI KYC has expired. Update now http://sbi-kyc-update.xyz",
            "Paise receive karne ke liye UPI PIN daalein. Offer sirf aaj tak",
            "This is CBI officer. You are under digital arrest. Do not disconnect the call",
            "पैसे पाने के लिए अपना यूपीआई पिन डालें"
    })
    void catchesScams(String message) {
        assertEquals(Level.SCAM, checker.check(message).level());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Your OTP for login is 482913. Do not share it with anyone. -SBI",
            "Kisi ko bhi OTP mat batana. Bank kabhi OTP nahi maangta",
            "Your Uber is arriving. Share the ride PIN 4821 with your driver after boarding",
            "Bhai notes bhej dena please, kal exam hai"
    })
    void neverCallsNormalMessagesScams(String message) {
        assertNotEquals(Level.SCAM, checker.check(message).level());
    }

    @Test
    void findingsPointAtTheRightWords() {
        String message = "Hello, please share your OTP now";
        Finding f = checker.check(message).findings().get(0);
        assertEquals("share your OTP", message.substring(f.start(), f.end()));
    }

    @Test
    void showsWhichWordsPushedTheModel() {
        String message = "Congratulations! Claim your reward now";
        var words = classifier.topWords(message, 6).stream()
                .map(w -> message.substring(w.start(), w.end())).toList();
        assertTrue(words.contains("Claim"), words.toString());
        assertTrue(checker.check("Bhai notes bhej dena please, kal exam hai").words().isEmpty());
    }

    @Test
    void classifierMatchesPython() throws Exception {
        try (var in = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/model_samples.tsv"), StandardCharsets.UTF_8))) {
            int count = 0;
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.split("\t", 2);
                assertEquals(Double.parseDouble(p[0]), classifier.score(p[1]), 0.0001, p[1]);
                count++;
            }
            assertTrue(count > 20);
        }
    }
}
