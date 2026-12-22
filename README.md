<p align="center">
  <img src="src/main/resources/images/lumi-logo.png" alt="LumiVault" width="140">
</p>

<h1 align="center">LumiVault</h1>

<p align="center">
  Sistema de gestión de inventario para comercios de blanquería, decoración y regalería.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-orange" alt="Java 21">
  <img src="https://img.shields.io/badge/JavaFX-21-blue" alt="JavaFX 21">
  <img src="https://img.shields.io/badge/SQLite-3-lightgrey" alt="SQLite">
  <img src="https://img.shields.io/badge/Gradle-8-02303A" alt="Gradle">
</p>

---

## Descripción

LumiVault es una aplicación de escritorio para administrar el stock de un comercio pequeño. Funciona de forma local, sin conexión a internet ni servidor: en Windows el catálogo SQLite se guarda en `%LOCALAPPDATA%\LumiVault\data` de la cuenta del mostrador.

## Funcionalidades

- **Productos**: alta, baja, búsqueda por nombre o ID y actualización de precios de costo y venta.
- **Categorías**: organización de productos por categoría.
- **Stock**: registro de entradas y salidas, con historial de movimientos por producto.
- **Resumen**: vista general del inventario y de la actividad reciente.
- **Backups automáticos**: en cada inicio se guarda una copia de la base en `data/backups/` (se conservan las últimas 20).

## Tecnologías

| Área        | Herramienta                          |
|-------------|--------------------------------------|
| Lenguaje    | Java 21                              |
| Interfaz    | JavaFX 21                            |
| Persistencia| SQLite (`sqlite-jdbc`)               |
| Build       | Gradle, Shadow, Launch4j             |
| Testing     | JUnit 5, Cucumber, Mockito, AssertJ, H2 |

## Requisitos

- JDK 21
- Para generar el ejecutable de Windows: `wget`, `sha256sum`, `unzip` y `zip` (los scripts están pensados para Linux)

## Uso

Ejecutar la aplicación en modo desarrollo:

```bash
./gradlew run
```

Gradle abre la copia persistente en `data/lumivault.db` del proyecto. El ejecutable de Windows abre `%LOCALAPPDATA%\LumiVault\data\lumivault.db` de la cuenta del mostrador. Sus respaldos quedan en `backups` junto a la base.

Ejecutar los tests:

```bash
./gradlew test
```

## Distribución para Windows

Desde Bash en la raíz del repositorio:

| Qué querés hacer | Comando | ZIP que genera |
|---|---|---|
| Probar el paquete localmente | `./build-windows.sh` | `dist/LumiVault-Windows.zip` |
| Preparar una entrega, por ejemplo la 2.0 | `./build-windows.sh 2.0` | `dist/LumiVault-v2.0-Windows.zip` |

Antes de entregar, corré `./gradlew test`. El script compila el programa, incluye el Java para Windows y verifica el ZIP. La primera ejecución descarga Java y las siguientes reutilizan la copia verificada. El ZIP contiene una carpeta `data/` vacía y las [instrucciones para el mostrador](docs/INSTRUCCIONES-WINDOWS.txt) como `README.txt`. El número de versión se usa para el paquete; los tags de Git se crean por separado.

Para un negocio nuevo que quiere empezar vacío, desde la carpeta del ZIP ejecutar una vez en cmd `jre\bin\java.exe -jar lib\lumiVault.jar --crear-catalogo`. Este comando rechaza un destino existente. Para actualizar el negocio de Marcelo, seguir los pasos siguientes.

## Actualizar el local de Marcelo

1. Desde la cuenta de Windows que comparten Marcelo y su padre, identificar la carpeta `data` que usaba v1. Confirmar un código y un precio recientes. Cerrar v1 y respaldar la carpeta completa, incluidos los archivos auxiliares de SQLite. Conservar la instalación anterior.
2. **Antes de abrir v2**, presionar **Win + R**, escribir `%LOCALAPPDATA%` y presionar Enter. En la ventana que se abre, crear a mano la carpeta `LumiVault` si todavía no existe. Copiar dentro la carpeta `data` respaldada. Verificar que exista `%LOCALAPPDATA%\LumiVault\data\lumivault.db`. Si ya hay un catálogo de v2 en ese destino, verificar cuál es el vigente y respaldar ambos antes de reemplazar nada.
3. Descomprimir el ZIP y abrir `LumiVault.exe` desde el acceso directo con la cuenta habitual. Verificar la ruta visible al pie del panel principal. Probar un cambio de precio, cerrar y volver a abrir como usuario común para comprobar que persiste.
4. Contar los productos de la base vigente y verificar ese mismo total en la versión nueva, aunque ya supere los 160. Comparar los códigos y precios con la copia de origen, incluidas las altas recientes y los códigos con ceros iniciales. Conservar el respaldo previo a cualquier migración. La base de depuración se reserva para pruebas.

## Estructura del proyecto

```
src/main/java/
├── controller/   Controlador y tipos de comando
├── database/     Conexión SQLite, creación de tablas y backups
├── model/        Entidades (Product, Category, Movement)
│   ├── command/  Operaciones del sistema (patrón Command)
│   └── factory/  Creación de productos (patrón Factory)
└── view/         Interfaz JavaFX y modo consola

src/test/
├── java/         Tests unitarios, de integración y de rendimiento
└── resources/features/   Escenarios Cucumber (BDD)
```

## Arquitectura

La aplicación sigue una estructura **MVC**. Cada acción que modifica el estado (agregar producto, registrar stock, etc.) se encapsula como un **Command**, que el `Controller` ejecuta a partir de un `CommandType`. La conexión a la base se gestiona con un **Singleton**.
