package com.aicte.smartverify.application.dto;

import com.aicte.smartverify.application.entity.ApplicationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationResponse {

    private Long id;
    private String title;
    private Long institutionId;
    private String institutionName;
    private Long createdById;
    private String createdByName;
    private String academicYear;
    private String description;
    private ApplicationStatus status;
    private Instant submittedAt;
    private Instant reviewedAt;
    private String reviewComment;
    private Instant createdAt;
    private Instant updatedAt;
}
