package com.aicte.smartverify.institution.repository;

import com.aicte.smartverify.institution.entity.UserInstitution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserInstitutionRepository extends JpaRepository<UserInstitution, Long> {

    List<UserInstitution> findByUserId(Long userId);

    List<UserInstitution> findByInstitutionId(Long institutionId);

    boolean existsByUserIdAndInstitutionId(Long userId, Long institutionId);

    Optional<UserInstitution> findByUserIdAndInstitutionId(Long userId, Long institutionId);
}
