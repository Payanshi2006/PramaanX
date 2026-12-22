package com.aicte.smartverify.verification.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class VerificationSourceTest {

    private static VerificationSource sourceFor(String domain) {
        return VerificationSource.builder()
                .name("Example Issuing Authority")
                .sourceType(VerificationMethod.QR)
                .allowedDomain(domain)
                .build();
    }

    @Test
    void newSourceIsActiveByDefault() {
        assertThat(sourceFor("verify.example.gov.in").isActive()).isTrue();
    }

    @Test
    void exactHostIsAllowed() {
        assertThat(sourceFor("verify.example.gov.in").allowsHost("verify.example.gov.in")).isTrue();
    }

    @Test
    void hostMatchIgnoresCaseAndSurroundingSpaces() {
        assertThat(sourceFor("Verify.Example.gov.in").allowsHost("  VERIFY.example.GOV.in ")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "example.gov.in",
            "evil.verify.example.gov.in",
            "verify.example.gov.in.evil.com",
            "verify.example.gov.in.",
            "verify-example.gov.in"
    })
    void subDomainsAndLookAlikeHostsAreRejected(String host) {
        assertThat(sourceFor("verify.example.gov.in").allowsHost(host)).isFalse();
    }

    @Test
    void inactiveSourceAllowsNothing() {
        VerificationSource source = sourceFor("verify.example.gov.in");
        source.setActive(false);

        assertThat(source.allowsHost("verify.example.gov.in")).isFalse();
    }

    @Test
    void sourceWithoutADomainAllowsNothing() {
        assertThat(sourceFor(null).allowsHost("verify.example.gov.in")).isFalse();
        assertThat(sourceFor("   ").allowsHost("verify.example.gov.in")).isFalse();
    }

    @Test
    void blankOrNullHostIsRejected() {
        VerificationSource source = sourceFor("verify.example.gov.in");

        assertThat(source.allowsHost(null)).isFalse();
        assertThat(source.allowsHost("  ")).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = VerificationMethod.class, names = {"QR", "DIGITAL_SIGNATURE", "API"})
    void automatedMethodsNeedNoPerson(VerificationMethod method) {
        assertThat(method.isAutomated()).isTrue();
        assertThat(method.requiresHumanAction()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = VerificationMethod.class, names = {"PORTAL", "MANUAL"})
    void portalAndManualChecksNeedAPerson(VerificationMethod method) {
        assertThat(method.isAutomated()).isFalse();
        assertThat(method.requiresHumanAction()).isTrue();
    }
}
