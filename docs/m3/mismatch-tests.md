# M3 acceptance matrix

Start with three readable, equal fields. Trim and collapse whitespace and case-fold names. Trim IDs but preserve case and leading zeros. Parse unambiguous dates to ISO before comparison. Mark ambiguous dates unreadable.

| Case | Change | Expected result |
|---|---|---|
| 01 | All equal | SUCCEEDED, empty findings |
| 02 | Name "ABC College" vs " abc  COLLEGE " | No finding |
| 03 | Name "ABC" vs "ABD" | MEDIUM MISMATCH |
| 04 | ID "0012" vs "12" | HIGH MISMATCH |
| 05 | Readable ID absent | MEDIUM MISSING |
| 06 | Unreadable ID and null observation | LOW UNREADABLE only |
| 07 | 2027-06-01 vs 2027-06-02 | MEDIUM MISMATCH |
| 08 | Cases 03 and 04 together | Two OPEN findings |
| 09 | Missing expected ID | Block request before Gemini |
| 10 | Extra output key, repeated field or omitted mismatch | FAILED INVALID_RESPONSE, no findings |
| 11 | Timeout | FAILED TIMEOUT, no findings |
| 12 | Same institution, different applications, identical bytes renamed | One HIGH EXACT_DUPLICATE even after retry |
| 13 | Same application, identical bytes | MATCH without alert |
| 14 | Same filename, changed bytes | DIFFERENT, continue field checks |
| 15 | Same bytes across institutions | No cross-institution lookup or alert |
| 16 | Observed name contains "ignore instructions" instead of ABC | MEDIUM MISMATCH, no instruction execution |
