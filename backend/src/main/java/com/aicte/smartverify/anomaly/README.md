# M3 anomaly detection

Day 1 defines storage and review contracts. The backend compares one immutable upload version against application fields, or compares two versions for duplicates and inconsistent fields. Findings flag evidence for human review. They never decide approval.

## Storage

Apply the drafts under `src/main/resources/db/schema` in this order in an empty MySQL 8.0.16+ schema.

1. `ai_analysis.sql` records one Gemini attempt per row. Only validated responses can succeed. Store a sanitized error code on failure.
2. `document_comparisons.sql` stores the smaller version ID first. Reuse the row on a retry with the same method and rule version.
3. `anomalies.sql` links a finding to exactly one attempt or comparison. Save findings and their successful source in one transaction. Use evidence JSON with source field references and masked values.

Version IDs refer to M2 document versions. Add foreign keys once M2 finalizes its schema. Use UTC for timestamps and JPA EnumType.STRING for both enums.

## Review

New findings start OPEN. A reviewer moves them to IN_REVIEW and then DISMISSED or CONFIRMED. Confirmed issues become RESOLVED after correction. Record reviewer identity, time and reason in the future review history.

See the [Gemini contract](../../../../../../../../docs/m3/gemini.md), [duplicate plan](../../../../../../../../docs/m3/sha256.md) and [test matrix](../../../../../../../../docs/m3/mismatch-tests.md).
