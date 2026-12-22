package com.aicte.smartverify.anomaly.dto;

import com.aicte.smartverify.anomaly.entity.DocumentComparison.Outcome;

public record DuplicateResult(long otherVersionId, Outcome outcome, boolean duplicateAnomaly) {}
