package com.smartverify.document.entity;

/**
 * Initial lifecycle states for an uploaded document.
 * Align package naming with the existing Spring Boot project structure.
 */
public enum DocumentStatus {
    UPLOADED,
    PROCESSING,
    PROCESSED,
    FAILED,
    MANUAL_REVIEW
}
