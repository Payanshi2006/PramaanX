# Reproducing a document comparison

M3 skips archived documents and uses the latest completed, readable extraction selected for the current version. If the latest extraction fails, M3 skips that version. A source needs at least one recognized label. For repeated labels, the first nonblank value wins. An explicit blank still counts as missing when no later value is present.

Each pair of eligible versions is compared once per extraction pair. Rerunning unchanged inputs reuses saved comparisons. After correcting OCR, create a new extraction to evaluate it again. Old review history remains visible.

| Check | Rule | Finding |
| --- | --- | --- |
| Missing value | A recognized field is blank or absent on either side. If neither source mentions it, skip it. | MEDIUM MISSING |
| Institution | Collapse whitespace, trim and lowercase using the root locale. Preserve punctuation. | MEDIUM MISMATCH |
| Address | Normalize case, expand rd and st, split into unique tokens. Require equal digit-bearing token sets and intersection divided by union of at least 0.80. | MEDIUM MISMATCH |
| Registration and certificate IDs | Trim outer whitespace. Preserve case and leading zeros. | HIGH MISMATCH |
| Issue and expiry dates | Try year-first, day-first, month-first and English month formats with strict calendar validation. Require exactly one distinct date. | LOW UNREADABLE if ambiguous or invalid, MEDIUM MISMATCH if dates differ |
| Exact duplicate | Group by institution, byte count and SHA-256, then verify the bytes. Only equal files in different applications of that institution raise an alert. | HIGH EXACT_DUPLICATE |

For example, 0012 and 12 differ. The date 01/02/2028 has two possible readings. Review the original before deciding which date was meant. An exact duplicate establishes byte equality only. It does not establish intent.

## Resolution

Start with OPEN, move to IN_REVIEW, then choose DISMISSED or CONFIRMED. Only confirmed findings can become RESOLVED. Every transition requires a nonblank comment of up to 1,000 characters. Severity describes review priority, not probability.

[Try the synthetic demo](../../sample-data/m3/README.md) or [review AI safeguards](ai-safeguards.md).
