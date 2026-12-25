package com.scamcheck.check;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinkCheckerTest {

    private final LinkChecker links = new LinkChecker();

    @ParameterizedTest
    @CsvSource({
            "http://sbi-kyc-update.xyz, fake_link",
            "http://amazon.in.offer-zone.com/win, fake_link",
            "bit.ly/kyc-now, short_link",
            "http://192.168.4.12/login, odd_link",
            "http://free-gift.top, risky_link"
    })
    void flagsBadLinks(String link, String expected) {
        assertEquals(expected, links.check("open " + link + " now").get(0).id());
    }

    @ParameterizedTest
    @CsvSource({"https://www.onlinesbi.sbi/login", "https://www.amazon.in/orders", "https://newsbits.com/today"})
    void leavesRealLinksAlone(String link) {
        assertTrue(links.check(link).isEmpty());
    }

    @Test
    void usesTheRealHostAfterAtSign() {
        assertEquals("evil.com", LinkChecker.host("http://sbi.co.in@evil.com/login"));
    }
}
