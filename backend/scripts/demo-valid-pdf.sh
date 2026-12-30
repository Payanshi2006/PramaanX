#!/usr/bin/env sh
# Day 10 M2 rehearsal: upload and extract the valid synthetic Fire NOC PDF.
set -eu

BASE_URL="${BASE_URL:-http://127.0.0.1:8080}"
JWT_TOKEN="${JWT_TOKEN:?Set JWT_TOKEN to a valid Bearer token}"
APPLICATION_ID="${APPLICATION_ID:?Set APPLICATION_ID to an editable application ID}"
SAMPLE_PDF="${SAMPLE_PDF:-sample-data/m2/inst001_fire_noc_valid.pdf}"
DOC_TYPE="${DOC_TYPE:-FIRE_NOC}"

if [ ! -f "${SAMPLE_PDF}" ]; then
  echo "ERROR: Missing sample file ${SAMPLE_PDF}" >&2
  exit 1
fi

echo "[1/2] Uploading ${SAMPLE_PDF} to application ${APPLICATION_ID}..."
UPLOAD_JSON="$(curl -sf -X POST "${BASE_URL}/api/documents/upload" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -F "file=@${SAMPLE_PDF};type=application/pdf" \
  -F "applicationId=${APPLICATION_ID}" \
  -F "documentTypeCode=${DOC_TYPE}")"
echo "${UPLOAD_JSON}"

DOC_ID="${DOC_ID:-$(printf '%s' "${UPLOAD_JSON}" | sed -n 's/.*"id"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' | head -n 1)}"
if [ -z "${DOC_ID}" ]; then
  echo "ERROR: Could not extract document id from upload response" >&2
  exit 1
fi

echo "[2/2] Triggering extraction for document ${DOC_ID}..."
curl -sf -X POST "${BASE_URL}/api/documents/${DOC_ID}/extract" \
  -H "Authorization: Bearer ${JWT_TOKEN}"
echo
