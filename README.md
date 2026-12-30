<p align="center">
  <img src="src/main/resources/images/lumi-logo.png" alt="Logo de LumiVault" width="140">
</p>

<h1 align="center">LumiVault</h1>

<p align="center"><strong>Consulta de precios y gestión del catálogo para comercios pequeños.</strong></p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-2E7D32?style=flat-square" alt="Java 21">
  <img src="https://img.shields.io/badge/JavaFX-interfaz-1B5E20?style=flat-square" alt="JavaFX">
  <img src="https://img.shields.io/badge/SQLite-local-37474F?style=flat-square" alt="SQLite">
  <img src="https://img.shields.io/badge/Windows-x64-0078D6?style=flat-square" alt="Windows x64">
  <img src="https://img.shields.io/badge/sin%20conexi%C3%B3n-offline-546E7A?style=flat-square" alt="Funciona sin conexión">
</p>

<p align="center">
  <a href="#capturas">Capturas</a> ·
  <a href="#instalaci%C3%B3n-en-windows">Instalación</a> ·
  <a href="#ejecutar-desde-el-c%C3%B3digo-fuente">Desde el código</a> ·
  <a href="#pruebas">Pruebas</a>
</p>

---

> **Dos tareas, una sola ventana.** En el mostrador, escanear, leer el precio y atender al siguiente cliente sin tocar el mouse. En la administración, reconocer el artículo, entender qué va a cambiar y corregirse antes de guardar.

LumiVault es una aplicación de escritorio que guarda sus datos localmente en SQLite. Permite consultar el precio de venta con un lector de códigos de barras o mediante búsqueda manual, y **funciona sin conexión a Internet** una vez instalada.

## Funcionalidades

- **Consulta inmediata:** por código de barras o por nombre, con el campo de escaneo siempre listo para el siguiente producto.
- **Precio legible de pie:** nombre y precio de venta en pesos argentinos, con el código como referencia y respetando los ceros iniciales.
- **Catálogo completo:** alta y baja de productos, gestión de categorías y edición de precios de compra y venta.
- **Ajustes con confirmación:** actualización por porcentaje o por monto fijo, con vista previa de los importes antes de guardar.
- **Historial y respaldos:** movimientos de stock, fecha del último cambio de precio y copias automáticas del catálogo al abrir la aplicación.

## Capturas

### Mostrador

<table>
  <tr>
    <td align="center" width="50%"><b>Lector listo</b><br><img src="docs/pictures/escanear.png" alt="Pantalla de mostrador con el lector de códigos listo" width="460"></td>
    <td align="center" width="50%"><b>Producto escaneado</b><br><img src="docs/pictures/producto_escaneado.png" alt="Resultado de un producto escaneado con nombre y precio de venta" width="460"></td>
  </tr>
</table>

### Administración

<table>
  <tr>
    <td align="center" width="50%"><b>Gestión de productos</b><br><img src="docs/pictures/gestion_de_productos.png" alt="Listado de productos con ficha y acciones" width="460"></td>
    <td align="center" width="50%"><b>Alta de producto</b><br><img src="docs/pictures/agregar_producto.png" alt="Formulario de alta de producto con vista previa" width="460"></td>
  </tr>
  <tr>
    <td align="center" width="50%"><b>Actualizar precios</b><br><img src="docs/pictures/actualizar_precios.png" alt="Ajuste de precios con vista previa y confirmación" width="460"></td>
    <td align="center" width="50%"><b>Gestión de categorías</b><br><img src="docs/pictures/gestion_de_categorias.png" alt="Listado de categorías con cantidad de productos" width="460"></td>
  </tr>
</table>

## Instalación en Windows

Descargá **`LumiVault-v2.0-Windows.zip`** desde la [última release](https://github.com/Amade0o/lumiVault/releases/latest), extraé la carpeta y abrí `LumiVault.exe` **sin modo administrador**. El paquete incluye el ejecutable, el JRE para Windows x64, las dependencias de la aplicación y `INSTRUCCIONES-WINDOWS.txt` junto al ejecutable.

El catálogo de una instalación de Windows vive en `%LOCALAPPDATA%\LumiVault\data`. Si al abrir el programa falta el catálogo, la propia ventana muestra la ruta y ofrece **«Abrir carpeta»** y **«Volver a intentar»**: copiá los archivos de datos del respaldo a esa carpeta y pulsá «Volver a intentar».

<details>
<summary>Inicializar un catálogo vacío en Windows</summary>

Desde PowerShell, en la carpeta extraída:

```powershell
.\jre\bin\java.exe -jar .\lib\lumiVault.jar --crear-catalogo
```

El comando rechaza un destino que ya contiene un archivo de catálogo.

</details>

## Ejecutar desde el código fuente

Instalá **Git** y un **JDK 21**. El repositorio incluye el Gradle Wrapper. La primera compilación necesita Internet para descargar Gradle y las dependencias.

```sh
git clone https://github.com/Amade0o/lumiVault.git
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

El resultado queda en `dist/LumiVault-v2.0-Windows.zip`. Incluye el ejecutable, el JRE para Windows x64, las dependencias de la aplicación y un TXT de instalación junto al ejecutable.

## Estructura del proyecto

| Ruta | Contenido |
| --- | --- |
| `src/main/java/view` | Interfaz JavaFX, consola y punto de entrada |
| `src/main/java/controller` | Operaciones que las vistas solicitan al catálogo |
| `src/main/java/model` | Productos, categorías, movimientos y comandos de escritura |
| `src/main/java/database` | Conexión SQLite, preparación del esquema y respaldos |
| `src/main/resources` | Estilos e imágenes |
| `src/test` | Pruebas automatizadas y escenarios Cucumber |

---

<p align="center">Java 21 · JavaFX · SQLite · Gradle · Shadow · Launch4j</p>
