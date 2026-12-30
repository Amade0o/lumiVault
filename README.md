<p align="center">
  <img src="src/main/resources/images/lumi-logo.png" alt="Logo de LumiVault" width="132">
</p>

<h1 align="center">LumiVault</h1>

<p align="center">Consulta de precios y gestión del catálogo para comercios pequeños.</p>

LumiVault es una aplicación de escritorio que guarda sus datos localmente en SQLite. Permite consultar el precio de venta en el mostrador con un lector de códigos de barras o mediante búsqueda manual. Funciona sin conexión a Internet una vez instalada.

## Funcionalidades

- Consulta de precios por código de barras o por nombre.
- Alta y baja de productos, gestión de categorías y edición de precios de compra y venta.
- Ajustes de venta por porcentaje y por monto fijo, con vista previa y confirmación.
- Registro de movimientos de stock e historial de cambios de precio.
- Respaldos automáticos del catálogo al abrir la aplicación.

## Ejecutar desde el código fuente

Instalá **Git** y un **JDK 21**. El repositorio incluye el Gradle Wrapper. La primera compilación necesita Internet para descargar Gradle y las dependencias.

```sh
git clone --branch v2 https://github.com/Amade0o/lumiVault.git
cd lumiVault
```

### Windows

En PowerShell, desde la raíz del repositorio:

```powershell
java -version
.\gradlew.bat run
```

### Linux

Desde una terminal en una sesión gráfica:

```bash
java -version
./gradlew run
```

`java -version` debe mostrar Java 21. La tarea `run` abre la interfaz JavaFX y usa `data/lumivault.db` dentro del repositorio. En un clon nuevo se crea un catálogo de desarrollo vacío. Para probar con datos existentes, copiá un duplicado a esa ruta con la aplicación cerrada. La carpeta `data/` está excluida de Git.

## Pruebas

| Sistema | Comando |
| --- | --- |
| Windows | `.\gradlew.bat test` |
| Linux | `./gradlew test` |

La suite incluye pruebas JUnit y escenarios Cucumber. Las pruebas que usan bases de datos trabajan con catálogos temporales y en memoria.

## Generar el paquete de Windows

Desde Linux, con `wget`, `sha256sum`, `zip` y `unzip` disponibles, ejecutá:

```bash
./build-windows.sh 2.0
```

El resultado queda en `dist/LumiVault-v2.0-Windows.zip`. Incluye el ejecutable, el JRE para Windows x64, las dependencias de la aplicación y un TXT de instalación junto al ejecutable. El catálogo de una instalación de Windows vive en `%LOCALAPPDATA%\LumiVault\data`.

Para inicializar un catálogo vacío en una instalación de Windows, ejecutá desde PowerShell en la carpeta extraída:

```powershell
.\jre\bin\java.exe -jar .\lib\lumiVault.jar --crear-catalogo
```

El comando rechaza un destino que ya contiene un archivo de catálogo.

## Estructura del proyecto

| Ruta | Contenido |
| --- | --- |
| `src/main/java/view` | Interfaz JavaFX, consola y punto de entrada |
| `src/main/java/controller` | Operaciones que las vistas solicitan al catálogo |
| `src/main/java/model` | Productos, categorías, movimientos y comandos de escritura |
| `src/main/java/database` | Conexión SQLite, preparación del esquema y respaldos |
| `src/main/resources` | Estilos e imágenes |
| `src/test` | Pruebas automatizadas y escenarios Cucumber |

La aplicación usa **Java 21**, **JavaFX**, **SQLite** y **Gradle**. Shadow empaqueta el JAR y Launch4j genera el ejecutable de Windows.
