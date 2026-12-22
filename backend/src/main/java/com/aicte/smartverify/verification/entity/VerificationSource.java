package com.aicte.smartverify.verification.entity;

import com.aicte.smartverify.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Locale;

/**
 * An authorised source that documents can be verified against, for example
 * an issuing authority's portal or API. Only sources listed here (and active)
 * may be contacted; this is the allowlist used when a QR code contains a URL.
 */
@Entity
@Table(
        name = "verification_sources",
        indexes = {
                @Index(name = "idx_vsrc_domain", columnList = "allowed_domain")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationSource extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 30)
    private VerificationMethod sourceType;

    /** Host name that URLs read from QR codes must match exactly, e.g. {@code verify.example.gov.in}. */
    @Column(name = "allowed_domain", length = 255)
    private String allowedDomain;

    @Builder.Default
    @Column(name = "active", nullable = false)
    private boolean active = true;

    /**
     * Returns true only if this source is active and {@code host} is exactly its allowed domain
     * (ignoring case). Sub-domains and look-alike hosts such as {@code example.gov.in.evil.com}
     * are not accepted.
     */
    public boolean allowsHost(String host) {
        if (!active || allowedDomain == null || allowedDomain.isBlank()) {
            return false;
        }
        if (host == null || host.isBlank()) {
            return false;
        }
        String allowed = allowedDomain.trim().toLowerCase(Locale.ROOT);
        String candidate = host.trim().toLowerCase(Locale.ROOT);
        return allowed.equals(candidate);
    }
}
