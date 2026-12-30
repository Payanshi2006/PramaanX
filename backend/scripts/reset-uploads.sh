#!/usr/bin/env sh
# Safely clears uploaded demo artifacts inside a target uploads directory
# without removing the directory itself. Requires CONFIRM_RESET=yes.
set -eu

UPLOADS_DIR="${UPLOADS_DIR:-./uploads}"
CONFIRM_RESET="${CONFIRM_RESET:-no}"

if [ "${CONFIRM_RESET}" != "yes" ]; then
  echo "Refusing to clear ${UPLOADS_DIR}: re-run with CONFIRM_RESET=yes" >&2
  exit 1
fi

case "${UPLOADS_DIR}" in
  ""|"/"|"."|"..")
    echo "Refusing unsafe UPLOADS_DIR='${UPLOADS_DIR}'" >&2
    exit 1
    ;;
esac

if [ ! -d "${UPLOADS_DIR}" ]; then
  echo "Nothing to clear: ${UPLOADS_DIR} does not exist"
  exit 0
fi

find "${UPLOADS_DIR}" -mindepth 1 -delete
echo "Cleared all files under ${UPLOADS_DIR}"
