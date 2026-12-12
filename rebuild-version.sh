#!/bin/bash
set -euo pipefail
read -rp 'Número de versión (ej. 2.0): ' version
if [[ -z "$version" ]]; then
    echo 'Debés indicar una versión.' >&2
    exit 1
fi
exec bash "$(dirname -- "${BASH_SOURCE[0]}")/build-windows.sh" "$version"
