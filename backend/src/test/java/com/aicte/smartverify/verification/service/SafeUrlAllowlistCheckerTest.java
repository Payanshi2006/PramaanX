package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.dto.UrlCheckResult;
import com.aicte.smartverify.verification.entity.VerificationMethod;
import com.aicte.smartverify.verification.entity.VerificationSource;
import com.aicte.smartverify.verification.repository.VerificationSourceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SafeUrlAllowlistCheckerTest {

    @Mock
    private VerificationSourceRepository sourceRepository;

    @InjectMocks
    private SafeUrlAllowlistChecker checker;

    private VerificationSource source(String domain, boolean active) {
        return VerificationSource.builder().id(1L).name("AICTE Portal")
                .sourceType(VerificationMethod.QR).allowedDomain(domain).active(active).build();
    }

    @Test
    void allowsExactActiveHttpsDomain() {
        when(sourceRepository.findFirstByAllowedDomainIgnoreCaseAndActiveTrue("verify.aicte-india.org"))
                .thenReturn(Optional.of(source("verify.aicte-india.org", true)));

        UrlCheckResult result = checker.check("https://VERIFY.aicte-india.org/noc/1");

        assertThat(result.isAllowed()).isTrue();
        assertThat(result.getNormalizedHost()).isEqualTo("verify.aicte-india.org");
    }

    @Test
    void blocksUnsafeSchemesPortsCredentialsAndIpLiterals() {
        assertThat(checker.check("http://verify.aicte-india.org/noc").isAllowed()).isFalse();
        assertThat(checker.check("https://user:pass@verify.aicte-india.org/noc").isAllowed()).isFalse();
        assertThat(checker.check("https://verify.aicte-india.org:8443/noc").isAllowed()).isFalse();
        assertThat(checker.check("https://127.0.0.1/noc").isAllowed()).isFalse();
        assertThat(checker.check("https://localhost/noc").isAllowed()).isFalse();
        verifyNoInteractions(sourceRepository);
    }

    @Test
    void blocksLookalikeAndInactiveSources() {
        when(sourceRepository.findFirstByAllowedDomainIgnoreCaseAndActiveTrue("aicte-india.org.evil.com"))
                .thenReturn(Optional.empty());
        when(sourceRepository.findFirstByAllowedDomainIgnoreCaseAndActiveTrue("verify.aicte-india.org"))
                .thenReturn(Optional.of(source("verify.aicte-india.org", false)));

        assertThat(checker.check("https://aicte-india.org.evil.com/fake").isAllowed()).isFalse();
        assertThat(checker.check("https://verify.aicte-india.org/noc").isAllowed()).isFalse();
    }

    @Test
    void blocksMalformedEmptyIpv6LocalAndDangerousSchemes() {
        assertThat(checker.check(null).isAllowed()).isFalse();
        assertThat(checker.check("   ").isAllowed()).isFalse();
        assertThat(checker.check("not a url with spaces").isAllowed()).isFalse();
        assertThat(checker.check("ftp://verify.aicte-india.org/file").isAllowed()).isFalse();
        assertThat(checker.check("javascript:alert(1)").isAllowed()).isFalse();
        assertThat(checker.check("data:text/html,<script>alert(1)</script>").isAllowed()).isFalse();
        assertThat(checker.check("file:///etc/passwd").isAllowed()).isFalse();
        assertThat(checker.check("https://[::1]/noc").isAllowed()).isFalse();
        assertThat(checker.check("https://router.local/noc").isAllowed()).isFalse();
        assertThat(checker.check("https://10.0.0.1/noc").isAllowed()).isFalse();
        assertThat(checker.check("https://192.168.1.5:443/noc").isAllowed()).isFalse();
        assertThat(checker.check("https:///missing-host").isAllowed()).isFalse();
        verifyNoInteractions(sourceRepository);
    }

    @Test
    void allowsExplicitPort443AndNormalizesTrailingSingleDot() {
        when(sourceRepository.findFirstByAllowedDomainIgnoreCaseAndActiveTrue("verify.aicte-india.org"))
                .thenReturn(Optional.of(source("verify.aicte-india.org", true)));

        assertThat(checker.check("https://verify.aicte-india.org:443/noc/9").isAllowed()).isTrue();
        assertThat(checker.check("https://verify.aicte-india.org./noc/9").isAllowed()).isTrue();
        assertThat(checker.check("https://verify.aicte-india.org.../noc/9").isAllowed()).isFalse();
    }
}
