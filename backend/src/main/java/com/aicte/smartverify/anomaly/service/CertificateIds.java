package com.aicte.smartverify.anomaly.service;

final class CertificateIds {
    static boolean matches(String left, String right) {
        return left.strip().equals(right.strip());
    }
}
