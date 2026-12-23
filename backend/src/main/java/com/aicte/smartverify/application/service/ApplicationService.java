package com.aicte.smartverify.application.service;

import com.aicte.smartverify.application.dto.ApplicationRequest;
import com.aicte.smartverify.application.dto.ApplicationResponse;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.application.entity.ApplicationStatus;
import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.institution.entity.Institution;
import com.aicte.smartverify.institution.repository.InstitutionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final InstitutionRepository institutionRepository;
    private final UserRepository userRepository;

    @Transactional
    public ApplicationResponse create(ApplicationRequest request, String currentUserEmail) {
        String academicYear = validateAcademicYear(request.getAcademicYear());

        Institution institution = institutionRepository.findById(request.getInstitutionId())
                .orElseThrow(() -> new ResourceNotFoundException("Institution", "id", request.getInstitutionId()));

        String normalizedEmail = currentUserEmail.trim().toLowerCase(Locale.ROOT);
        User currentUser = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", normalizedEmail));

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
    public List<ApplicationResponse> findAll(ApplicationStatus status, Long institutionId) {
        List<Application> applications;
        if (institutionId != null && status != null) {
            applications = applicationRepository.findByInstitutionIdAndStatus(institutionId, status);
        } else if (institutionId != null) {
            applications = applicationRepository.findByInstitutionId(institutionId);
        } else if (status != null) {
            applications = applicationRepository.findByStatus(status);
        } else {
            applications = applicationRepository.findAll();
        }
        return applications.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ApplicationResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public ApplicationResponse update(Long id, ApplicationRequest request) {
        Application application = getOrThrow(id);
        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw new IllegalArgumentException("Only DRAFT applications can be edited");
        }

        String academicYear = validateAcademicYear(request.getAcademicYear());
        Institution institution = institutionRepository.findById(request.getInstitutionId())
                .orElseThrow(() -> new ResourceNotFoundException("Institution", "id", request.getInstitutionId()));

        application.setTitle(request.getTitle().trim());
        application.setInstitution(institution);
        application.setAcademicYear(academicYear);
        application.setDescription(normalizeOptional(request.getDescription()));

        Application updated = applicationRepository.save(application);
        return toResponse(updated);
    }

    @Transactional
    public void delete(Long id) {
        Application application = getOrThrow(id);
        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw new IllegalArgumentException("Only DRAFT applications can be deleted");
        }
        applicationRepository.delete(application);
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
