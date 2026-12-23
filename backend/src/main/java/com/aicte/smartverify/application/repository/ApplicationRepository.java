package com.aicte.smartverify.application.repository;

import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.application.entity.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByInstitutionId(Long institutionId);

    List<Application> findByInstitutionIdIn(Collection<Long> institutionIds);

    List<Application> findByStatus(ApplicationStatus status);

    List<Application> findByInstitutionIdAndStatus(Long institutionId, ApplicationStatus status);

    List<Application> findByCreatedById(Long userId);
}
