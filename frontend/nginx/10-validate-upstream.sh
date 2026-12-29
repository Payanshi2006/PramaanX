#!/bin/sh
set -eu
case "$BACKEND_HOST" in
  ""|*[!a-zA-Z0-9._-]*) echo "BACKEND_HOST must be a Docker service name or hostname" >&2; exit 1 ;;
esac
case "$BACKEND_PORT" in
  ""|*[!0-9]*) echo "BACKEND_PORT must be numeric" >&2; exit 1 ;;
esac
if [ "$BACKEND_PORT" -lt 1 ] || [ "$BACKEND_PORT" -gt 65535 ]; then
  echo "BACKEND_PORT must be between 1 and 65535" >&2; exit 1
fi
