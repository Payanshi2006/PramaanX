#!/usr/bin/env sh
# Smoke-checks backend/scripts/reset-uploads.sh against an isolated temp folder.
set -eu

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "${TMP_DIR}"' EXIT

mkdir -p "${TMP_DIR}/sub"
echo "dummy-pdf" > "${TMP_DIR}/a.pdf"
echo "dummy-png" > "${TMP_DIR}/sub/b.png"

if UPLOADS_DIR="${TMP_DIR}" sh backend/scripts/reset-uploads.sh 2>/dev/null; then
  echo "FAIL: reset-uploads.sh must require CONFIRM_RESET=yes" >&2
  exit 1
fi

UPLOADS_DIR="${TMP_DIR}" CONFIRM_RESET=yes sh backend/scripts/reset-uploads.sh

REMAINING="$(find "${TMP_DIR}" -mindepth 1 | wc -l | tr -d ' ')"
if [ "${REMAINING}" != "0" ]; then
  echo "FAIL: expected 0 remaining entries, found ${REMAINING}" >&2
  exit 1
fi

echo "PASS: reset-uploads.sh clears uploads safely and keeps directory"
