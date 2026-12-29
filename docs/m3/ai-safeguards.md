# How M3 uses advisory AI

An officer or admin can compare an application's documents without a Gemini key. Local rules run first. Neither a match nor an AI finding changes the application decision. Reviewers should open the linked source versions before confirming or dismissing a finding.

## When a request leaves the backend

M3 takes the first complete, unambiguous source in ascending version ID order as a reference. This is a comparison baseline, not proof of correctness. A question mark, a replacement character or an ambiguous expiry date can trigger an advisory check on another source. Without a suitable reference the advisory step is skipped.

The backend sends only institution name, registration ID and expiry date. Each contains the reference value, observation and readability flag. An unreadable date is sent as a null observation. Names are normalized and IDs retain leading zeros. The request excludes the original file, full OCR, address, contact fields, comments and document identifiers.

**Privacy limitation.** The three allowed fields can contain identifiable text. The filter rejects values longer than 256 characters, control characters and email-like values containing @. It cannot detect every phone number or personal name embedded in a field. Use synthetic records for demos. Keep the key in backend configuration and leave it blank when external processing is inappropriate.

## How responses are checked

The prompt treats OCR as untrusted data. The backend requires a single completed candidate and validates the parsed object against the [v1 contract](gemini.md). It recomputes the findings locally. A missing, repeated, extra or contradictory finding invalidates the result. The advisory service cannot invent a severity or silently remove a discrepancy.

A timeout gets one retry. Missing configuration, network failure, invalid input and invalid output produce failed attempts with short error codes. A failed attempt adds no AI findings. Local results remain available. Zero new findings may also mean that a comparison was already saved.

## Evidence and decisions

The review panel shows masked values. Short values are hidden and longer values retain the final two characters. Authorized reviewers can download the original evidence, which is sensitive. Review comments stay in review history. The application timeline records the actor and status change without the comment. Avoid including contact details or credentials in review notes.
