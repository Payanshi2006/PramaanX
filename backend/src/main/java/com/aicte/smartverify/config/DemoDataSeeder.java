package com.aicte.smartverify.config;

import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.application.entity.ApplicationStatus;
import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.entity.AuditLog;
import com.aicte.smartverify.audit.repository.AuditLogRepository;
import com.aicte.smartverify.auth.entity.Role;
import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.RoleRepository;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.RuleType;
import com.aicte.smartverify.compliance.repository.ComplianceRuleRepository;
import com.aicte.smartverify.document.entity.DocumentType;
import com.aicte.smartverify.document.repository.DocumentTypeRepository;
import com.aicte.smartverify.institution.entity.Institution;
import com.aicte.smartverify.institution.entity.UserInstitution;
import com.aicte.smartverify.institution.repository.InstitutionRepository;
import com.aicte.smartverify.institution.repository.UserInstitutionRepository;
import com.aicte.smartverify.notification.entity.Notification;
import com.aicte.smartverify.notification.repository.NotificationRepository;
import com.aicte.smartverify.verification.entity.VerificationMethod;
import com.aicte.smartverify.verification.entity.VerificationSource;
import com.aicte.smartverify.verification.repository.VerificationSourceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Opt-in, idempotent demo data loader for local mentor demos.
 * Enable with: app.seed.demo-data=true (or APP_SEED_DEMO_DATA=true) and DEMO_USER_PASSWORD (min 8 chars).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.seed.demo-data", havingValue = "true")
@RequiredArgsConstructor
public class DemoDataSeeder implements ApplicationRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final InstitutionRepository institutionRepository;
    private final UserInstitutionRepository userInstitutionRepository;
    private final ApplicationRepository applicationRepository;
    private final DocumentTypeRepository documentTypeRepository;
    private final ComplianceRuleRepository complianceRuleRepository;
    private final VerificationSourceRepository verificationSourceRepository;
    private final AuditLogRepository auditLogRepository;
    private final NotificationRepository notificationRepository;

    @Value("${app.seed.demo-password:${DEMO_USER_PASSWORD:}}")
    private String demoPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (demoPassword == null || demoPassword.length() < 8) {
            log.warn("Skipping demo data seeding: set DEMO_USER_PASSWORD (min 8 characters) when app.seed.demo-data=true");
            return;
        }

        User admin = ensureUser("Demo Admin", "admin@smartverify.local", RoleName.ADMIN);
        User officer = ensureUser("Demo Officer", "officer@smartverify.local", RoleName.OFFICER);
        User instUser = ensureUser("Demo Institution", "institution@smartverify.local", RoleName.INSTITUTION);

        seedDocumentTypes();
        seedComplianceRules();
        seedVerificationSources();

        Institution instA = ensureInstitution(
                "DEMO-INST-001",
                "PramaanX Demo Institute of Technology",
                "Maharashtra",
                "Pune",
                "contact@demo-inst.edu.in",
                "Sector 12, Demo Knowledge Park, Pune"
        );
        Institution instB = ensureInstitution(
                "DEMO-INST-002",
                "Bharat Model Engineering College",
                "Karnataka",
                "Bengaluru",
                "office@bharat-model.edu.in",
                "42 Innovation Avenue, Bengaluru"
        );

        ensureLink(instUser, instA, true);

        if (applicationRepository.count() == 0) {
            Instant now = Instant.now();

            applicationRepository.save(Application.builder()
                    .title("Extension of Approval 2026-2027")
                    .institution(instA)
                    .createdBy(instUser)
                    .academicYear("2026-2027")
                    .description("Draft annual EoA submission awaiting Fire NOC and faculty roster uploads.")
                    .status(ApplicationStatus.DRAFT)
                    .build());

            Application submitted = applicationRepository.save(Application.builder()
                    .title("New B.Tech AI & Data Science Intake 2026-2027")
                    .institution(instA)
                    .createdBy(instUser)
                    .academicYear("2026-2027")
                    .description("Proposal for 60 additional intake seats with updated infrastructure proof.")
                    .status(ApplicationStatus.SUBMITTED)
                    .submittedAt(now.minus(2, ChronoUnit.DAYS))
                    .build());

            Application underReview = applicationRepository.save(Application.builder()
                    .title("Renewal & Infrastructure Review 2026-2027")
                    .institution(instA)
                    .createdBy(instUser)
                    .academicYear("2026-2027")
                    .description("Complete package currently under officer verification and compliance review.")
                    .status(ApplicationStatus.UNDER_REVIEW)
                    .submittedAt(now.minus(5, ChronoUnit.DAYS))
                    .build());

            Application approved = applicationRepository.save(Application.builder()
                    .title("PG Diploma Compliance Renewal 2025-2026")
                    .institution(instA)
                    .createdBy(instUser)
                    .academicYear("2025-2026")
                    .description("Previous academic year compliance submission approved after checklist review.")
                    .status(ApplicationStatus.APPROVED)
                    .submittedAt(now.minus(30, ChronoUnit.DAYS))
                    .reviewedAt(now.minus(20, ChronoUnit.DAYS))
                    .reviewComment("All mandatory documents verified with no unresolved anomalies.")
                    .build());

            Application rejected = applicationRepository.save(Application.builder()
                    .title("Campus Safety Re-verification 2025-2026")
                    .institution(instB)
                    .createdBy(admin)
                    .academicYear("2025-2026")
                    .description("Second institution sample used to demonstrate Officer access vs Institution 403 isolation.")
                    .status(ApplicationStatus.REJECTED)
                    .submittedAt(now.minus(18, ChronoUnit.DAYS))
                    .reviewedAt(now.minus(10, ChronoUnit.DAYS))
                    .reviewComment("Expired Fire Safety NOC submitted; please re-apply with renewed certificate.")
                    .build());

            seedAudit(submitted.getId(), instUser, "Status changed from DRAFT to SUBMITTED");
            seedAudit(underReview.getId(), instUser, "Status changed from DRAFT to SUBMITTED");
            seedAudit(underReview.getId(), officer, "Status changed from SUBMITTED to UNDER_REVIEW");
            seedAudit(approved.getId(), officer, "Status changed from UNDER_REVIEW to APPROVED: All mandatory documents verified.");
            seedAudit(rejected.getId(), officer, "Status changed from UNDER_REVIEW to REJECTED: Expired Fire Safety NOC submitted.");

            seedNotification(
                    instUser.getId(),
                    underReview.getId(),
                    "Application Under Review",
                    "Your application 'Renewal & Infrastructure Review 2026-2027' is now being reviewed by an officer."
            );
            seedNotification(
                    officer.getId(),
                    submitted.getId(),
                    "New Submission Ready",
                    "PramaanX Demo Institute submitted 'New B.Tech AI & Data Science Intake 2026-2027'."
            );

            log.info("Seeded 5 demo applications, audit logs, and notifications.");
        }

        log.info("Demo data initialization complete (institutions, document types, rules, verification sources).");
    }

    private User ensureUser(String fullName, String email, RoleName roleName) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            Role role = roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(Role.builder()
                            .name(roleName)
                            .description("Default role: " + roleName)
                            .build()));
            return userRepository.save(User.builder()
                    .fullName(fullName)
                    .email(email)
                    .password(passwordEncoder.encode(demoPassword))
                    .role(role)
                    .active(true)
                    .build());
        });
    }

    private Institution ensureInstitution(
            String aicteCode, String name, String state, String city, String email, String address
    ) {
        return institutionRepository.findByAicteCode(aicteCode)
                .orElseGet(() -> institutionRepository.save(Institution.builder()
                        .aicteCode(aicteCode)
                        .name(name)
                        .state(state)
                        .city(city)
                        .email(email)
                        .address(address)
                        .phone("+91-20-55500100")
                        .active(true)
                        .build()));
    }

    private void ensureLink(User user, Institution institution, boolean primaryContact) {
        if (!userInstitutionRepository.existsByUserIdAndInstitutionId(user.getId(), institution.getId())) {
            userInstitutionRepository.save(UserInstitution.builder()
                    .user(user)
                    .institution(institution)
                    .primaryContact(primaryContact)
                    .build());
        }
    }

    private void seedDocumentTypes() {
        ensureDocType("AFFILIATION_LETTER", "Affiliation Letter", "University or board affiliation approval letter.", false);
        ensureDocType("FIRE_NOC", "Fire Safety NOC", "Municipal or Fire Department No Objection Certificate.", true);
        ensureDocType("LAND_CERTIFICATE", "Land Ownership Certificate", "Land ownership or lease registration document.", true);
        ensureDocType("BUILDING_SAFETY", "Building Safety Certificate", "Structural stability and building plan approval.", true);
        ensureDocType("FACULTY_ROSTER", "Faculty Roster", "Declared faculty count and qualification sheet.", false);
    }

    private void ensureDocType(String code, String name, String description, boolean ocrRequired) {
        if (documentTypeRepository.findByCodeAndActiveTrue(code).isEmpty()) {
            documentTypeRepository.save(DocumentType.builder()
                    .code(code)
                    .name(name)
                    .description(description)
                    .ocrRequired(ocrRequired)
                    .active(true)
                    .build());
        }
    }

    private void seedComplianceRules() {
        ensureRule("EOA-DOC-01", "Affiliation letter must be uploaded", "EOA", RuleType.REQUIRED_DOCUMENT, "AFFILIATION_LETTER", true);
        ensureRule("EOA-DOC-02", "Valid Fire Safety NOC must be uploaded", "EOA", RuleType.REQUIRED_DOCUMENT, "FIRE_NOC", true);
        ensureRule("EOA-DOC-03", "Land ownership or lease certificate must be uploaded", "EOA", RuleType.REQUIRED_DOCUMENT, "LAND_CERTIFICATE", true);
        ensureRule("EOA-DOC-04", "Building safety certificate must be uploaded", "EOA", RuleType.REQUIRED_DOCUMENT, "BUILDING_SAFETY", true);
        ensureRule("EOA-EXP-01", "Fire Safety NOC must not be expired", "EOA", RuleType.EXPIRY_CHECK, "FIRE_NOC", true);
        ensureRule("EOA-MAN-01", "Manual faculty qualification spot-check", "EOA", RuleType.MANUAL_CHECK, null, false);
    }

    private void ensureRule(
            String code, String description, String category, RuleType ruleType, String docType, boolean mandatory
    ) {
        if (!complianceRuleRepository.existsByRuleCodeIgnoreCase(code)) {
            complianceRuleRepository.save(ComplianceRule.builder()
                    .ruleCode(code)
                    .description(description)
                    .applicationCategory(category)
                    .ruleType(ruleType)
                    .requiredDocumentType(docType)
                    .mandatory(mandatory)
                    .active(true)
                    .build());
        }
    }

    private void seedVerificationSources() {
        ensureSource("AICTE Demo QR Registry", VerificationMethod.QR, "verify.example.gov.in");
        ensureSource("State Fire Safety Portal", VerificationMethod.PORTAL, "firenoc.example.gov.in");
        ensureSource("Manual Official Verification", VerificationMethod.MANUAL, null);
    }

    private void ensureSource(String name, VerificationMethod method, String allowedDomain) {
        if (!verificationSourceRepository.existsByNameIgnoreCase(name)) {
            verificationSourceRepository.save(VerificationSource.builder()
                    .name(name)
                    .sourceType(method)
                    .allowedDomain(allowedDomain)
                    .active(true)
                    .build());
        }
    }

    private void seedAudit(Long applicationId, User actor, String summary) {
        auditLogRepository.save(AuditLog.builder()
                .applicationId(applicationId)
                .actorUserId(actor.getId())
                .actorName(actor.getFullName())
                .action(AuditAction.APPLICATION_STATUS_CHANGED)
                .summary(summary)
                .build());
    }

    private void seedNotification(Long recipientId, Long applicationId, String title, String message) {
        notificationRepository.save(Notification.builder()
                .recipientId(recipientId)
                .applicationId(applicationId)
                .title(title)
                .message(message)
                .build());
    }
}
