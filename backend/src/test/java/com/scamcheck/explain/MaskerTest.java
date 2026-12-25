package com.scamcheck.explain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MaskerTest {

    @Test
    void hidesNumbersAndIds() {
        assertEquals("Call [number hidden] or pay [id hidden]", Masker.mask("Call +91 98765 43210 or pay ravi@okaxis"));
    }

    @Test
    void keepsAmounts() {
        assertEquals("Pay Rs 1999 today", Masker.mask("Pay Rs 1999 today"));
    }
}
