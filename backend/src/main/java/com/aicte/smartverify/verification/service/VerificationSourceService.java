package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.verification.dto.VerificationSourceRequest;
import com.aicte.smartverify.verification.dto.VerificationSourceResponse;
import com.aicte.smartverify.verification.entity.VerificationMethod;
import com.aicte.smartverify.verification.entity.VerificationSource;
import com.aicte.smartverify.verification.repository.VerificationSourceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Manages the allowlisted verification source registry used by QR/API checks. */
@Service
@RequiredArgsConstructor
public class VerificationSourceService {

    private static final Pattern HOSTNAME = Pattern.compile("^[a-z0-9](?:[a-z0-9.-]*[a-z0-9])?$");

    private final VerificationSourceRepository repository;

    @Transactional(readOnly = true)
    public List<VerificationSourceResponse> list(Boolean activeOnly) {
        List<VerificationSource> rows = Boolean.TRUE.equals(activeOnly)
                ? repository.findByActiveTrueOrderByNameAsc()
                : repository.findAll(Sort.by(Sort.Direction.ASC, "name"));
        return rows.stream().map(VerificationSourceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public VerificationSourceResponse getById(Long id) {
        return VerificationSourceResponse.from(findOrThrow(id));
    }

    @Transactional
    public VerificationSourceResponse create(VerificationSourceRequest request) {
        String name = normalizeName(request.name());
        if (repository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("Verification source already exists with name: " + name);
        }
        String domain = validateAndNormalizeDomain(request.sourceType(), request.allowedDomain());
        VerificationSource source = VerificationSource.builder()
                .name(name)
                .sourceType(request.sourceType())
                .allowedDomain(domain)
                .active(request.active() == null || request.active())
                .build();
        return VerificationSourceResponse.from(repository.save(source));
    }

    @Transactional
    public VerificationSourceResponse update(Long id, VerificationSourceRequest request) {
        VerificationSource source = findOrThrow(id);
        String name = normalizeName(request.name());
        repository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("Verification source already exists with name: " + name);
                });
        String domain = validateAndNormalizeDomain(request.sourceType(), request.allowedDomain());
        source.setName(name);
        source.setSourceType(request.sourceType());
        source.setAllowedDomain(domain);
        if (request.active() != null) {
            source.setActive(request.active());
        }
        return VerificationSourceResponse.from(repository.save(source));
    }

    @Transactional
    public VerificationSourceResponse deactivate(Long id) {
        VerificationSource source = findOrThrow(id);
        source.setActive(false);
        return VerificationSourceResponse.from(repository.save(source));
    }

    private VerificationSource findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Verification source", "id", id));
    }

    private String normalizeName(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Source name is required");
        }
        return raw.strip();
    }

    private String validateAndNormalizeDomain(VerificationMethod method, String rawDomain) {
        if (method == null) {
            throw new IllegalArgumentException("Source type is required");
        }
        boolean requiresDomain = method == VerificationMethod.QR
                || method == VerificationMethod.API
                || method == VerificationMethod.PORTAL;
        if (rawDomain == null || rawDomain.isBlank()) {
            if (requiresDomain) {
                throw new IllegalArgumentException(
                        "Allowed domain is required for " + method + " verification sources");
            }
            return null;
        }
        String normalized = rawDomain.strip().toLowerCase(Locale.ROOT).replaceAll("\\.$", "");
        if (normalized.contains("://") || normalized.contains("/") || normalized.contains(":")
                || normalized.contains(" ") || !HOSTNAME.matcher(normalized).matches()
                || "localhost".equals(normalized) || normalized.endsWith(".local")) {
            throw new IllegalArgumentException(
                    "Allowed domain must be a valid hostname without scheme, port, or path");
        }
        return normalized;
    }
}
