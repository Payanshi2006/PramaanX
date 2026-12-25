package com.aicte.smartverify.verification.dto;

import com.aicte.smartverify.verification.entity.VerificationSource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Decision from {@code SafeUrlAllowlistChecker} for a QR URL. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UrlCheckResult {

    private boolean allowed;
    private String rawUrl;
    private String normalizedHost;
    private VerificationSource matchedSource;
    private String reason;

    public static UrlCheckResult allow(String url, String host, VerificationSource source) {
        return UrlCheckResult.builder().allowed(true).rawUrl(url).normalizedHost(host)
                .matchedSource(source).reason("Matched active source: " + source.getName()).build();
    }

    public static UrlCheckResult block(String url, String host, String reason) {
        return UrlCheckResult.builder().allowed(false).rawUrl(url).normalizedHost(host).reason(reason).build();
    }
}
