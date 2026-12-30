#!/usr/bin/env sh
# Verify Tesseract OCR, Linux tessdata path, persistent upload volume,
# and optional end-to-end document upload inside the running backend container.
set -eu

CONTAINER="${CONTAINER:-pramaanx-m3-backend-1}"
BASE_URL="${BASE_URL:-http://127.0.0.1:18081}"
SAMPLE_FILE="${SAMPLE_FILE:-sample-data/m2/inst001_fire_noc_valid.pdf}"
DOC_TYPE="${DOC_TYPE:-FIRE_NOC}"

echo "[1/4] Checking Tesseract binary inside ${CONTAINER}..."
docker exec "${CONTAINER}" tesseract --version | head -n 1

echo "[2/4] Checking Linux TESSDATA_PREFIX and eng.traineddata..."
docker exec "${CONTAINER}" sh -c '
  echo "TESSDATA_PREFIX=${TESSDATA_PREFIX:-<unset>}"
  test -f "${TESSDATA_PREFIX}/eng.traineddata"
  echo "OK: ${TESSDATA_PREFIX}/eng.traineddata found"
'

echo "[3/4] Checking persistent upload volume mount (/data/uploads)..."
docker exec "${CONTAINER}" sh -c '
  test -d /data/uploads
  touch /data/uploads/.m2-write-check && rm -f /data/uploads/.m2-write-check
  echo "OK: /data/uploads is writable"
'

echo "[4/4] Checking multipart upload endpoint..."
if [ -n "${JWT_TOKEN:-}" ] && [ -n "${APPLICATION_ID:-}" ]; then
  if [ ! -f "${SAMPLE_FILE}" ]; then
    echo "ERROR: sample file not found: ${SAMPLE_FILE}" >&2
    exit 1
  fi
  RESPONSE="$(curl -sS -w "\n%{http_code}" -X POST "${BASE_URL}/api/documents/upload" \
    -H "Authorization: Bearer ${JWT_TOKEN}" \
    -F "file=@${SAMPLE_FILE};type=application/pdf" \
    -F "applicationId=${APPLICATION_ID}" \
    -F "documentTypeCode=${DOC_TYPE}")"
  HTTP_CODE="$(printf '%s\n' "${RESPONSE}" | tail -n 1)"
  echo "Upload HTTP status: ${HTTP_CODE}"
  printf '%s\n' "${RESPONSE}" | sed '$d'
  test "${HTTP_CODE}" -eq 201
else
  echo "SKIP: Set JWT_TOKEN and APPLICATION_ID to run live upload verification."
fi
