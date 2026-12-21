# Compliance Module (Owner: M4)

Evaluates an application against configurable checklist rules.

## Packages
`controller` / `service` / `repository` / `entity` / `dto`

## Flow
1. Load the active rules for the application category.
2. Check each rule against the application's documents.
3. Save one result per rule, with a reason and the evidence document.
4. Send unclear cases to manual review.

## Principles
- Rules are stored in the database, not hard-coded.
- Results are advisory. Authorised officials make the final decision.
