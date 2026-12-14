#!/bin/bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"

# Uso: ./build-windows.sh para probar; ./build-windows.sh 2.0 para una entrega.
if (( $# > 1 )) || [[ $# == 1 && -z "$1" ]]; then
    echo "Uso: ./build-windows.sh [versión]" >&2
    exit 1
fi
version=${1-}
zip_name=LumiVault-Windows.zip
if [[ -n "$version" ]]; then
    if [[ ! "$version" =~ ^[0-9]+(\.[0-9]+)+$ ]]; then
        echo "Número de versión inválido: $version" >&2
        exit 1
    fi
    zip_name="LumiVault-v${version}-Windows.zip"
fi

mkdir -p dist/jre-cache
staging=$(mktemp -d "$PWD/dist/.package.XXXXXXXX")
trap 'rm -rf -- "$staging"' EXIT

# Reutiliza el Java de Windows descargado y comprueba su huella antes de incluirlo.
jre_archive=OpenJDK21U-jre_x64_windows_hotspot_21.0.2_13.zip
jre_cache="$PWD/dist/jre-cache/$jre_archive"
jre_sha256=a29b88541bc11276de4c4cbdfac60e374ef8a34a415f61cb02a2b6a46f0e1064
if [[ ! -f "$jre_cache" ]]; then
    wget -q --show-progress -O "$staging/$jre_archive" \
        "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.2%2B13/$jre_archive"
    printf '%s  %s\n' "$jre_sha256" "$staging/$jre_archive" | sha256sum --check
    mv -- "$staging/$jre_archive" "$jre_cache"
fi
printf '%s  %s\n' "$jre_sha256" "$jre_cache" | sha256sum --check

./gradlew shadowJar createExe

package="$staging/LumiVault"
mkdir -p "$package/lib" "$package/data"
cp build/launch4j/LumiVault.exe "$package/"
cp build/libs/lumiVault.jar "$package/lib/"
unzip -q "$jre_cache" -d "$staging"
mv -- "$staging/jdk-21.0.2+13-jre" "$package/jre"
test -s "$package/jre/bin/java.exe"

cp docs/INSTRUCCIONES-WINDOWS.txt "$package/README.txt"

if [[ -n "$version" ]]; then
    printf 'LumiVault v%s\nFecha: %s\n' "$version" "$(date +%F)" > "$package/VERSION.txt"
fi

# Publica el ZIP solo si abre correctamente y no contiene catálogos del negocio.
(
    cd "$staging"
    zip -qr "$zip_name" LumiVault/
    unzip -tq "$zip_name"
    unzip -Z1 "$zip_name" | awk '
        /^LumiVault\/data\/.+/ || /\.(db|sqlite|sqlite3)(-(wal|shm|journal))?$/ {
            print "Archivo de datos inesperado: " $0 > "/dev/stderr"
            invalid = 1
        }
        END { exit invalid }
    '
)
mv -T -- "$staging/$zip_name" "dist/$zip_name"
printf 'ZIP verificado: dist/%s\n' "$zip_name"
