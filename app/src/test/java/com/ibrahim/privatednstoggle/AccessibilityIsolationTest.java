package com.ibrahim.privatednstoggle;

import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AccessibilityIsolationTest {
    private static final String PKG = "com.ibrahim.telenorquizauto";
    private static final String QUIZ_CLS = "com.ibrahim.telenorquizauto.QuizAccessibilityService";
    private static final String DNS_CLS = "com.ibrahim.privatednstoggle.DnsAccessibilityService";

    @Test public void quizServiceOnlyReturnsFalseForDns() {
        assertFalse(DnsController.isServiceEnabledInList(PKG + "/" + QUIZ_CLS, PKG, DNS_CLS));
        assertFalse(DnsController.isServiceEnabledInList(PKG + "/.QuizAccessibilityService", PKG, DNS_CLS));
    }

    @Test public void dnsServiceReturnsTrueForExactMatch() {
        assertTrue(DnsController.isServiceEnabledInList(PKG + "/" + DNS_CLS, PKG, DNS_CLS));
        assertTrue(DnsController.isServiceEnabledInList(
                PKG + "/" + QUIZ_CLS + ":" + PKG + "/" + DNS_CLS, PKG, DNS_CLS));
    }

    @Test public void nullOrEmptyReturnsFalse() {
        assertFalse(DnsController.isServiceEnabledInList(null, PKG, DNS_CLS));
        assertFalse(DnsController.isServiceEnabledInList("", PKG, DNS_CLS));
    }
}
