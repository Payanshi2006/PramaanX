package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.entity.VerificationSource;
import com.aicte.smartverify.verification.repository.VerificationSourceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Opt-in, idempotent seeder for default verification sources.
 * Enable with {@code app.seed.m4-defaults=true} ({@code APP_SEED_M4_DEFAULTS=true}).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.seed.m4-defaults", havingValue = "true")
@RequiredArgsConstructor
public class VerificationSourceSeeder implements ApplicationRunner {

    private final VerificationSourceRepository sourceRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int created = seedDefaults();
        log.info("M4 verification source seeding complete ({} new sources added).", created);
    }

    public int seedDefaults() {
        int created = 0;
        for (M4DefaultSourceCatalog.SourceSeed seed : M4DefaultSourceCatalog.DEFAULT_SOURCES) {
            if (!sourceRepository.existsByNameIgnoreCase(seed.name())) {
                sourceRepository.save(VerificationSource.builder()
                        .name(seed.name())
                        .sourceType(seed.method())
                        .allowedDomain(seed.allowedDomain())
                        .active(true)
                        .build());
                created++;
            }
        }
        return created;
    }
}
