package com.aicte.smartverify.institution.service;

import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.institution.dto.InstitutionRequest;
import com.aicte.smartverify.institution.dto.InstitutionResponse;
import com.aicte.smartverify.institution.entity.Institution;
import com.aicte.smartverify.institution.entity.UserInstitution;
import com.aicte.smartverify.institution.repository.InstitutionRepository;
import com.aicte.smartverify.institution.repository.UserInstitutionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class InstitutionService {

    private final InstitutionRepository institutionRepository;
    private final UserInstitutionRepository userInstitutionRepository;
    private final UserRepository userRepository;

    @Transactional
    public InstitutionResponse create(InstitutionRequest request, String currentUserEmail) {
        String aicteCode = request.getAicteCode().trim();
        if (institutionRepository.existsByAicteCode(aicteCode)) {
            throw new IllegalArgumentException("Institution with AICTE code '" + aicteCode + "' already exists");
        }

        String normalizedUserEmail = currentUserEmail.trim().toLowerCase(Locale.ROOT);
        User currentUser = userRepository.findByEmail(normalizedUserEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", normalizedUserEmail));

        Institution institution = Institution.builder()
                .name(request.getName().trim())
                .aicteCode(aicteCode)
                .state(request.getState().trim())
                .city(request.getCity().trim())
                .email(request.getEmail().trim().toLowerCase(Locale.ROOT))
                .address(normalizeOptional(request.getAddress()))
                .phone(normalizeOptional(request.getPhone()))
                .active(true)
                .build();

        Institution saved = institutionRepository.save(institution);

        if (currentUser.getRole().getName() == RoleName.INSTITUTION) {
            UserInstitution link = UserInstitution.builder()
                    .user(currentUser)
                    .institution(saved)
                    .primaryContact(true)
                    .build();
            userInstitutionRepository.save(link);
        }

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<InstitutionResponse> findAll() {
        return institutionRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public InstitutionResponse findById(Long id) {
        Institution institution = getOrThrow(id);
        return toResponse(institution);
    }

    @Transactional
    public InstitutionResponse update(Long id, InstitutionRequest request) {
        Institution institution = getOrThrow(id);

        String aicteCode = request.getAicteCode().trim();
        if (!institution.getAicteCode().equals(aicteCode) && institutionRepository.existsByAicteCode(aicteCode)) {
            throw new IllegalArgumentException("Institution with AICTE code '" + aicteCode + "' already exists");
        }

        institution.setName(request.getName().trim());
        institution.setAicteCode(aicteCode);
        institution.setState(request.getState().trim());
        institution.setCity(request.getCity().trim());
        institution.setEmail(request.getEmail().trim().toLowerCase(Locale.ROOT));
        institution.setAddress(normalizeOptional(request.getAddress()));
        institution.setPhone(normalizeOptional(request.getPhone()));

        Institution updated = institutionRepository.save(institution);
        return toResponse(updated);
    }

    @Transactional
    public void delete(Long id) {
        Institution institution = getOrThrow(id);
        institutionRepository.delete(institution);
    }

    private Institution getOrThrow(Long id) {
        return institutionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Institution", "id", id));
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private InstitutionResponse toResponse(Institution institution) {
        return InstitutionResponse.builder()
                .id(institution.getId())
                .name(institution.getName())
                .aicteCode(institution.getAicteCode())
                .state(institution.getState())
                .city(institution.getCity())
                .email(institution.getEmail())
                .address(institution.getAddress())
                .phone(institution.getPhone())
                .active(institution.isActive())
                .createdAt(institution.getCreatedAt())
                .updatedAt(institution.getUpdatedAt())
                .build();
    }
}
