package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.dto.VerificationSourceRequest;
import com.aicte.smartverify.verification.dto.VerificationSourceResponse;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationSourceServiceTest {

    @Mock private VerificationSourceRepository repository;

    @InjectMocks
    private VerificationSourceService service;

    @Test
    void createNormalizesDomainAndDefaultsActiveTrue() {
        when(repository.existsByNameIgnoreCase("AICTE Portal")).thenReturn(false);
        when(repository.save(any(VerificationSource.class))).thenAnswer(inv -> {
            VerificationSource s = inv.getArgument(0);
            s.setId(3L);
            return s;
        });

        VerificationSourceResponse created = service.create(new VerificationSourceRequest(
                "  AICTE Portal  ", VerificationMethod.QR, "Verify.AICTE-India.ORG.", null));

        assertThat(created.id()).isEqualTo(3L);
        assertThat(created.name()).isEqualTo("AICTE Portal");
        assertThat(created.allowedDomain()).isEqualTo("verify.aicte-india.org");
        assertThat(created.active()).isTrue();
    }

    @Test
    void createRejectsDuplicateNameAndInvalidDomains() {
        when(repository.existsByNameIgnoreCase("Dup")).thenReturn(true);
        assertThatThrownBy(() -> service.create(
                new VerificationSourceRequest("Dup", VerificationMethod.QR, "a.gov.in", true)))
                .isInstanceOf(IllegalArgumentException.class);

        when(repository.existsByNameIgnoreCase("Bad")).thenReturn(false);
        assertThatThrownBy(() -> service.create(
                new VerificationSourceRequest("Bad", VerificationMethod.QR, "https://a.gov.in/path", true)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.create(
                new VerificationSourceRequest("Bad", VerificationMethod.QR, " ", true)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deactivateTurnsSourceOff() {
        VerificationSource src = VerificationSource.builder()
                .id(5L).name("Portal").sourceType(VerificationMethod.PORTAL)
                .allowedDomain("portal.gov.in").active(true).build();
        when(repository.findById(5L)).thenReturn(Optional.of(src));
        when(repository.save(any(VerificationSource.class))).thenAnswer(inv -> inv.getArgument(0));

        VerificationSourceResponse res = service.deactivate(5L);

        assertThat(res.active()).isFalse();
    }
}
