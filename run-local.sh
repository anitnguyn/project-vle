#!/usr/bin/env bash
set -euo pipefail
if [[ $# -ne 1 ]]; then echo "Usage: ./run-local.sh vle-bff|course-service|submission-service"; exit 1; fi
case "$1" in vle-bff|course-service|submission-service) cd "$1" ;; *) echo "Unknown project: $1"; exit 2 ;; esac
mvn spring-boot:run
