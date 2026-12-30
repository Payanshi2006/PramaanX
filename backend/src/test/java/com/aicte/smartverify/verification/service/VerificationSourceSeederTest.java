package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.entity.VerificationSource;
import com.aicte.smartverify.verification.repository.VerificationSourceRepository;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VerificationSourceSeederTest {

    @Test
    void seedsDefaultSourcesIdempotentlyWithoutDuplicates() {
        VerificationSourceRepository repo = mock(VerificationSourceRepository.class);
        Set<String> names = new HashSet<>();
        when(repo.existsByNameIgnoreCase(any())).thenAnswer(inv -> names.contains(inv.getArgument(0)));
        when(repo.save(any(VerificationSource.class))).thenAnswer(inv -> {
            VerificationSource s = inv.getArgument(0);
            names.add(s.getName());
            return s;
        });

        VerificationSourceSeeder seeder = new VerificationSourceSeeder(repo);
        assertEquals(M4DefaultSourceCatalog.DEFAULT_SOURCES.size(), seeder.seedDefaults());
        assertEquals(0, seeder.seedDefaults());
        assertEquals(M4DefaultSourceCatalog.DEFAULT_SOURCES.size(), names.size());
    }
}
