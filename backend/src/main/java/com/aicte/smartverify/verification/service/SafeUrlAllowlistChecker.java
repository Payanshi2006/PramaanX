package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.dto.UrlCheckResult;
import com.aicte.smartverify.verification.entity.VerificationSource;
import com.aicte.smartverify.verification.repository.VerificationSourceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Validates QR URLs without opening them: HTTPS only, no credentials/custom ports/IPs,
 * and exact host match against an active {@link VerificationSource}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SafeUrlAllowlistChecker {

    private static final Pattern IPV4 = Pattern.compile("^(\\d{1,3}\\.){3}\\d{1,3}$");

    private final VerificationSourceRepository sourceRepository;

    public UrlCheckResult check(String candidateUrl) {
        if (candidateUrl == null || candidateUrl.isBlank()) {
            return UrlCheckResult.block(candidateUrl, null, "QR URL is empty");
        }
        String trimmed = candidateUrl.trim();
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException ex) {
            return UrlCheckResult.block(trimmed, null, "Malformed QR URL");
        }

        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            return UrlCheckResult.block(trimmed, null, "Only HTTPS URLs are permitted");
        }
        if (uri.getRawUserInfo() != null && !uri.getRawUserInfo().isBlank()) {
            return UrlCheckResult.block(trimmed, null, "URLs with embedded credentials are blocked");
        }
        if (uri.getPort() != -1 && uri.getPort() != 443) {
            return UrlCheckResult.block(trimmed, null, "Non-standard port blocked: " + uri.getPort());
        }
        String rawHost = uri.getHost();
        if (rawHost == null || rawHost.isBlank()) {
            return UrlCheckResult.block(trimmed, null, "QR URL has no valid hostname");
        }

        String host = rawHost.trim().toLowerCase(Locale.ROOT).replaceAll("\\.+$", "");
        if ("localhost".equals(host) || host.endsWith(".local") || host.contains(":") || IPV4.matcher(host).matches()) {
            return UrlCheckResult.block(trimmed, host, "Localhost or IP-literal URLs are blocked");
        }

        Optional<VerificationSource> sourceOpt = sourceRepository.findFirstByAllowedDomainIgnoreCaseAndActiveTrue(host);
        if (sourceOpt.isEmpty() || !sourceOpt.get().allowsHost(host)) {
            log.warn("Blocked untrusted QR host: {}", host);
            return UrlCheckResult.block(trimmed, host, "Host '" + host + "' is not in the active allowlist");
        }
        return UrlCheckResult.allow(trimmed, host, sourceOpt.get());
    }
}
