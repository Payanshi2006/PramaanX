#!/usr/bin/env sh
# Day 10 M2 rehearsal: upload blurry Fire NOC scan, run OCR, then submit a manual correction.
set -eu

BASE_URL="${BASE_URL:-http://127.0.0.1:8080}"
JWT_TOKEN="${JWT_TOKEN:?Set JWT_TOKEN to a valid Bearer token}"
APPLICATION_ID="${APPLICATION_ID:?Set APPLICATION_ID to an editable application ID}"
SAMPLE_PNG="${SAMPLE_PNG:-sample-data/m2/inst001_fire_noc_blurry_scan.png}"
DOC_TYPE="${DOC_TYPE:-FIRE_NOC}"

if [ ! -f "${SAMPLE_PNG}" ]; then
  echo "ERROR: Missing sample file ${SAMPLE_PNG}" >&2
  exit 1
fi

echo "[1/3] Uploading blurry scan ${SAMPLE_PNG}..."
UPLOAD_JSON="$(curl -sf -X POST "${BASE_URL}/api/documents/upload" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -F "file=@${SAMPLE_PNG};type=image/png" \
  -F "applicationId=${APPLICATION_ID}" \
  -F "documentTypeCode=${DOC_TYPE}")"
echo "${UPLOAD_JSON}"

DOC_ID="${DOC_ID:-$(printf '%s' "${UPLOAD_JSON}" | sed -n 's/.*"id"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' | head -n 1)}"
if [ -z "${DOC_ID}" ]; then
  echo "ERROR: Could not extract document id from upload response" >&2
  exit 1
fi

echo "[2/3] Running Tesseract OCR extraction for document ${DOC_ID}..."
curl -sf -X POST "${BASE_URL}/api/documents/${DOC_ID}/extract" \
  -H "Authorization: Bearer ${JWT_TOKEN}"
echo

echo "[3/3] Submitting manual correction for document ${DOC_ID}..."
curl -sf -X PUT "${BASE_URL}/api/documents/${DOC_ID}/extracted-data" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{
    "institutionName": "Apex Institute of Technology",
    "certificateNumber": "NOC/2026/FIRE-0012",
    "issueDate": "2026-01-15",
    "expiryDate": "2028-01-14",
    "address": "Plot 14, Knowledge Park III, Greater Noida, Uttar Pradesh 201310"
  }'
echo
