package com.aicte.smartverify.compliance.entity;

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

/**
 * One configurable line of a compliance checklist, for example
 * "EOA-DOC-01: Affidavit / undertaking is uploaded".
 *
 * <p>Rules live in the database so officials can change them without a code change.
 * They are never hard-deleted because compliance results point at them; a rule that is
 * no longer needed is deactivated instead.
 */
@Entity
@Table(
        name = "compliance_rules",
        indexes = {
                @Index(name = "idx_crule_category", columnList = "application_category")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceRule extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Short unique code such as {@code EOA-DOC-01}. */
    @Column(name = "rule_code", nullable = false, unique = true, length = 50)
    private String ruleCode;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    /** Application category the rule belongs to, e.g. {@code EOA}. */
    @Column(name = "application_category", nullable = false, length = 50)
    private String applicationCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 30)
    private RuleType ruleType;

    /** Document type the rule looks for, e.g. {@code NOC}. Null means "any document". */
    @Column(name = "required_document_type", length = 50)
    private String requiredDocumentType;

    /** A failed mandatory rule makes the application non-compliant. */
    @Builder.Default
    @Column(name = "mandatory", nullable = false)
    private boolean mandatory = true;

    @Builder.Default
    @Column(name = "active", nullable = false)
    private boolean active = true;

    /** True when this rule belongs to the given category (ignoring case). */
    public boolean appliesTo(String category) {
        return category != null && applicationCategory != null
                && applicationCategory.equalsIgnoreCase(category.trim());
    }

    /** Switches the rule off without deleting it. Safe to call more than once. */
    public void deactivate() {
        this.active = false;
    }
}
