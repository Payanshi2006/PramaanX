package com.aicte.smartverify.application.service;

import com.aicte.smartverify.application.dto.ApplicationDecisionRequest;
import com.aicte.smartverify.application.dto.ApplicationRequest;
import com.aicte.smartverify.application.dto.ApplicationResponse;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.application.entity.ApplicationStatus;
import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.institution.entity.Institution;
import com.aicte.smartverify.institution.repository.InstitutionRepository;
import com.aicte.smartverify.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final InstitutionRepository institutionRepository;
    private final OwnershipGuard ownershipGuard;
    private final AuditService auditService;

    @Transactional
    public ApplicationResponse create(ApplicationRequest request, String currentUserEmail) {
        String academicYear = validateAcademicYear(request.getAcademicYear());

        Institution institution = institutionRepository.findById(request.getInstitutionId())
                .orElseThrow(() -> new ResourceNotFoundException("Institution", "id", request.getInstitutionId()));

        User currentUser = ownershipGuard.getCurrentUser(currentUserEmail);
        if (!ownershipGuard.canAccessInstitution(currentUser, institution.getId())) {
            throw new AccessDeniedException("You do not have access to create applications for this institution");
        }

        Application application = Application.builder()
                .title(request.getTitle().trim())
                .institution(institution)
                .createdBy(currentUser)
                .academicYear(academicYear)
                .description(normalizeOptional(request.getDescription()))
                .status(ApplicationStatus.DRAFT)
                .build();

        Application saved = applicationRepository.save(application);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll(ApplicationStatus status, Long institutionId, String currentUserEmail) {
        User currentUser = ownershipGuard.getCurrentUser(currentUserEmail);
        List<Application> applications;

        if (ownershipGuard.isPrivileged(currentUser)) {
            if (institutionId != null && status != null) {
                applications = applicationRepository.findByInstitutionIdAndStatus(institutionId, status);
            } else if (institutionId != null) {
                applications = applicationRepository.findByInstitutionId(institutionId);
            } else if (status != null) {
                applications = applicationRepository.findByStatus(status);
            } else {
                applications = applicationRepository.findAll();
            }
        } else if (institutionId != null) {
            if (!ownershipGuard.canAccessInstitution(currentUser, institutionId)) {
                throw new AccessDeniedException("You do not have access to this institution's applications");
            }
            applications = status != null
                    ? applicationRepository.findByInstitutionIdAndStatus(institutionId, status)
                    : applicationRepository.findByInstitutionId(institutionId);
        } else {
            Set<Long> allowedInstitutionIds = ownershipGuard.getAccessibleInstitutionIds(currentUser);
            if (allowedInstitutionIds.isEmpty()) {
                return List.of();
            }
            applications = applicationRepository.findByInstitutionIdIn(allowedInstitutionIds)
                    .stream()
                    .filter(app -> status == null || app.getStatus() == status)
                    .toList();
        }

        return applications.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ApplicationResponse findById(Long id, String currentUserEmail) {
        Application application = getOrThrow(id);
        ownershipGuard.requireApplicationAccess(currentUserEmail, application);
        return toResponse(application);
    }

    @Transactional
    public ApplicationResponse update(Long id, ApplicationRequest request, String currentUserEmail) {
        Application application = getOrThrow(id);
        ownershipGuard.requireApplicationAccess(currentUserEmail, application);

        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw new IllegalArgumentException("Only DRAFT applications can be edited");
        }

        String academicYear = validateAcademicYear(request.getAcademicYear());
        Institution institution = institutionRepository.findById(request.getInstitutionId())
                .orElseThrow(() -> new ResourceNotFoundException("Institution", "id", request.getInstitutionId()));

        if (!institution.getId().equals(application.getInstitution().getId())) {
            ownershipGuard.requireInstitutionAccess(currentUserEmail, institution.getId());
        }

        application.setTitle(request.getTitle().trim());
        application.setInstitution(institution);
        application.setAcademicYear(academicYear);
        application.setDescription(normalizeOptional(request.getDescription()));

        Application updated = applicationRepository.save(application);
        return toResponse(updated);
    }

    @Transactional
    public void delete(Long id, String currentUserEmail) {
        Application application = getOrThrow(id);
        ownershipGuard.requireApplicationAccess(currentUserEmail, application);

        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw new IllegalArgumentException("Only DRAFT applications can be deleted");
        }
        applicationRepository.delete(application);
    }

    @Transactional
    public ApplicationResponse submit(Long id, String currentUserEmail) {
        User actor = ownershipGuard.getCurrentUser(currentUserEmail);
        Application application = getOrThrow(id);
        ownershipGuard.requireApplicationAccess(currentUserEmail, application);

        ApplicationStatus previous = application.getStatus();
        validateTransition(previous, ApplicationStatus.SUBMITTED);

        application.setStatus(ApplicationStatus.SUBMITTED);
        application.setSubmittedAt(Instant.now());

        Application saved = applicationRepository.save(application);
        auditService.recordApplicationEvent(
                saved.getId(),
                actor,
                AuditAction.APPLICATION_STATUS_CHANGED,
                "Status changed from " + previous + " to " + ApplicationStatus.SUBMITTED
        );
        return toResponse(saved);
    }

    @Transactional
    public ApplicationResponse applyDecision(Long id, ApplicationDecisionRequest request, String currentUserEmail) {
        User reviewer = ownershipGuard.getCurrentUser(currentUserEmail);
        if (!ownershipGuard.isPrivileged(reviewer)) {
            throw new AccessDeniedException("Only OFFICER or ADMIN users can review or decide applications");
        }

        Application application = getOrThrow(id);
        ApplicationStatus previous = application.getStatus();
        ApplicationStatus targetStatus = request.getStatus();
        if (targetStatus == ApplicationStatus.DRAFT || targetStatus == ApplicationStatus.SUBMITTED) {
            throw new IllegalArgumentException("Reviewer decision must be UNDER_REVIEW, APPROVED, or REJECTED");
        }
        validateTransition(previous, targetStatus);

        String comment = normalizeOptional(request.getComment());
        if (targetStatus.isTerminal() && comment == null) {
            throw new IllegalArgumentException("A decision comment is required when approving or rejecting an application");
        }

        application.setStatus(targetStatus);
        if (comment != null) {
            application.setReviewComment(comment);
        }
        if (targetStatus.isTerminal()) {
            application.setReviewedAt(Instant.now());
        }

        Application saved = applicationRepository.save(application);
        String summary = "Status changed from " + previous + " to " + targetStatus
                + (comment != null ? ": " + comment : "");
        auditService.recordApplicationEvent(
                saved.getId(),
                reviewer,
                AuditAction.APPLICATION_STATUS_CHANGED,
                summary
        );
        return toResponse(saved);
    }

    private void validateTransition(ApplicationStatus current, ApplicationStatus target) {
        if (!current.canTransitionTo(target)) {
            throw new IllegalStateException("Invalid status transition from " + current + " to " + target);
        }
    }

    private Application getOrThrow(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", id));
    }

    private String validateAcademicYear(String rawAcademicYear) {
        String trimmed = rawAcademicYear.trim();
        String[] parts = trimmed.split("-");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Academic year must use YYYY-YYYY format, e.g. 2026-2027");
        }
        int startYear;
        int endYear;
        try {
            startYear = Integer.parseInt(parts[0]);
            endYear = Integer.parseInt(parts[1]);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Academic year must use YYYY-YYYY format, e.g. 2026-2027");
        }
        if (endYear != startYear + 1) {
            throw new IllegalArgumentException("Academic year must contain consecutive years, e.g. 2026-2027");
        }
        return trimmed;
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private ApplicationResponse toResponse(Application application) {
        return ApplicationResponse.builder()
                .id(application.getId())
                .title(application.getTitle())
                .institutionId(application.getInstitution().getId())
                .institutionName(application.getInstitution().getName())
                .createdById(application.getCreatedBy().getId())
                .createdByName(application.getCreatedBy().getFullName())
                .academicYear(application.getAcademicYear())
                .description(application.getDescription())
                .status(application.getStatus())
                .submittedAt(application.getSubmittedAt())
                .reviewedAt(application.getReviewedAt())
                .reviewComment(application.getReviewComment())
                .createdAt(application.getCreatedAt())
                .updatedAt(application.getUpdatedAt())
                .build();
    }
}
