#!/bin/bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"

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

cat > "$package/README.txt" << 'EOF'
╔══════════════════════════════════════════════════════════════╗
║                      LUMIVAULT                               ║
║              Sistema de Gestión de Inventario                ║
╚══════════════════════════════════════════════════════════════╝

INSTRUCCIONES DE USO:
────────────────────────────────────────────────────────────────

1. Haz doble clic en "LumiVault.exe" para iniciar la aplicación

2. Para crear un acceso directo en el escritorio:
   - Clic derecho sobre "LumiVault.exe"
   - Selecciona "Crear acceso directo"
   - Arrastra el acceso directo a tu escritorio

3. Las bases de datos se guardan automáticamente en la carpeta "data"

4. IMPORTANTE: No borres ni muevas la carpeta "jre" - es necesaria
   para que el programa funcione.

5. Puedes copiar toda la carpeta "LumiVault" a otro PC o USB
   y funcionará sin necesidad de instalar nada.

────────────────────────────────────────────────────────────────
ACTUALIZACIÓN DESDE UNA VERSIÓN ANTERIOR

Cerrá el programa anterior y guardá una copia de la carpeta data que usás en el local.
Descomprimí esta versión en una carpeta nueva con permiso de escritura.
Antes de abrirla, copiá allí la carpeta data respaldada. Verificá que quede
data/lumivault.db dentro de la carpeta nueva. Abrí el programa desde esa carpeta
y comprobá tus últimos productos y precios. Si la lista aparece vacía, cerrá
el programa y revisá la ubicación de la base. Conservá la instalación anterior.

CONTENIDO DE LA CARPETA:
────────────────────────────────────────────────────────────────

LumiVault.exe    → Ejecutable principal (haz doble clic aquí)
jre/             → Java Runtime (no tocar)
lib/             → Librerías de la aplicación (no tocar)
data/            → Tus bases de datos se guardan aquí
README.txt       → Este archivo

────────────────────────────────────────────────────────────────

¡Disfruta usando LumiVault!

EOF

if [[ -n "$version" ]]; then
    printf 'LumiVault v%s\nFecha: %s\n' "$version" "$(date +%F)" > "$package/VERSION.txt"
fi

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
