# Day 9 M3 verification

## Final project run

After the message and formatting changes, the full Maven suite passed 366 tests and the frontend passed 60 tests. Neither suite reported failures or skips. The Vite production build and ESLint on the changed M3 frontend files passed. The final run includes the two new fallback message tests.

## Initial focused run

Checkpoint after the comparison, wording and prompt changes on feature/m3-day9-safeguards, based on 5fb39c5.

| Check | Result |
| --- | --- |
| Maven anomaly package | 67 passed, zero failures, errors or skips |
| Node anomaly review and Gemini boundary tests | 3 passed |
| Vite production build | Passed |

The regression tests cover repeated blank OCR labels, leading zeros, case differences, order-independent evidence IDs and neutral document labels. The suite also exercises duplicate files, mismatched synthetic PDFs, review transitions, unavailable credentials, malformed responses and timeout retry.

Run `pwsh -File docs/m3/test-day7.ps1` from the repository root to repeat these checks. The suite uses simulated Gemini responses. These results do not cover a live provider, a browser session or a database restart. The working tree included the local development configuration. Later tests may increase the counts.
