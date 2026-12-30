# Pendientes de LumiVault

Una casilla con `[ ]` indica una tarea pendiente y una con `[x]` indica una tarea finalizada y verificada. Las casillas con sangría son pasos de la tarea de arriba. Las comprobaciones que requieren el equipo del local o una función nueva tienen su propia casilla.

Marcelo carga los productos y sus precios de venta. Su padre, de sesenta y pico de años, usa el programa el 99 % del tiempo para consultar precios en el mostrador. Antes los buscaba en papel y se confundía. El criterio para decidir qué agregar o quitar es que él pueda escanear y leer el precio correcto al instante, y que Marcelo pueda mantener el catálogo con comodidad. Hay seis meses de carga real que preservar.

El responsable del proyecto es estudiante avanzado de Computación en la UNRC. Quiere poder entender y mantener cada cambio. Antes de intervenir, explicar qué se propone y esperar su indicación. Los commits quedan a su cargo.

## Organización del trabajo

- [x] Agregar casillas a las tareas documentadas y registrar en AGENTS.md la doble revisión, el marcado automático al finalizar y la consulta antes de empezar otra tarea.
- [x] Unificar los pedidos, las propuestas y el seguimiento en este archivo.
- [x] Registrar para los próximos chats cómo contrastar los cambios con la base que Marcelo cargó con la v1.
- [x] Crear la rama local `v2` desde `main` y documentar en AGENTS.md cómo crear e integrar las ramas de arreglos.
- [x] Ordenar la lista para que las comprobaciones del local y de las funciones futuras tengan casillas propias.

## Orden de trabajo acordado

1. [x] **Marcar la versión final 1 en GitHub.** El 7 de diciembre de 2026 se verificó que el tag publicado `v1.0` apunta al commit `142b8ac` («Botones de menu mas grandes»), la entrega a Marcelo.
2. [x] **Cargar la base de Marcelo en una copia de trabajo del programa.** El 7 de diciembre de 2026 se abrió la copia en `../Referencia-v1-Marcelo/data/lumivault.db` con el JAR del ZIP entregado. Para volver a abrirla en consola desde el repositorio, usar `cd ../Referencia-v1-Marcelo` y luego `java -jar lumiVault.jar console`. Se cotejaron los 160 productos por código, nombre, categoría y precio de venta, incluidos seis códigos con cero inicial. Después de las consultas, la copia y sus respaldos coincidieron byte por byte con el original en `../ULTIMA BASE DE DATOS/data/lumivault.db`. La copia de trabajo queda fuera del repositorio y del paquete distribuible.
   - [x] **Depurar con los datos de Marcelo desde `./gradlew run`.** El proyecto usa su propia copia persistente en `data/lumivault.db`, ignorada por Git. Se verificaron los 160 productos y las cuatro categorías. La base de desarrollo anterior (tres productos) quedó en `data/antes-de-marcelo.db`. El archivo recibido de Marcelo queda reservado como original.
3. [x] **Buscar bugs y analizar fiabilidad, funcionalidad, rendimiento y prácticas de código.** Diagnóstico realizado en `v2` sobre `7775f09`. Se revisaron el arranque, las vistas JavaFX y consola, modelos, controlador, comandos, persistencia, respaldos, pruebas y scripts de entrega. Las reproducciones usaron copias descartables.
4. **Estabilizar la aplicación existente.** Seguir los [arreglos técnicos pendientes](#arreglos-técnicos-pendientes) por prioridad, con cambios chicos y comprobables. Las pruebas aisladas, las escrituras completas y la recuperación del catálogo ya tienen sus comprobaciones registradas.
5. **Implementar los cambios del negocio** después de los arreglos prioritarios. Los pedidos están en [Mostrador e interfaz](#mostrador-e-interfaz), [Administración de productos y precios](#administración-de-productos-y-precios) y [Categorías](#categorías).
6. **Validar y entregar la v2.** Seguir las [pruebas en el local y entrega](#pruebas-en-el-local-y-entrega) con el catálogo vigente de Marcelo.

- [x] Documentar la diferencia entre el original recibido, la copia de v1 y la copia de desarrollo.

## Arreglos técnicos pendientes

Los tres arreglos de categorías están verificados. Las mejoras de administración quedan en [Categorías](#categorías).

Para cada problema que aparezca, anotar qué falla y elegir el arreglo más simple. Priorizar los fallos que afecten productos, precios, historial o recuperación de datos y comprobarlos con una copia en SQLite. Si se observa una demora al buscar, cargar o actualizar productos, medirla y priorizar las esperas que se noten en el mostrador.

## Fiabilidad verificada en desarrollo

- [x] **Pedir una elección de categoría en el alta de JavaFX.** El selector empieza vacío y Aceptar se habilita al elegir. En una copia se comprobó que Enter sin selección y Cancelar evitan altas accidentales. Al reabrir, los dos productos de control conservaron las categorías elegidas.

- [x] **Evitar categorías duplicadas al crear.** Se compara el nombre sin distinguir mayúsculas, tildes de las vocales ni espacios sobrantes. Se conserva la escritura original y se distingue la ñ de la n. El aviso identifica la categoría existente en castellano.
- [x] **Mostrar la cantidad de productos al intentar eliminar una categoría.** En JavaFX sobre una copia se comprobaron categorías con 0, 1, 14 y 35 productos.
- [x] **Evitar que una baja deje productos sin categoría.** JavaFX y la consola bloquearon la baja de Electricidad y de `categoria prueba` en copias independientes. Se conservaron los 160 productos, sus precios y sus vínculos. Se comprobó que una categoría vacía admite cancelar o confirmar la baja y que un producto con stock cero también impide eliminar su categoría.

- [x] **Trasladar los productos al eliminar una categoría.** La confirmación muestra la cantidad y preselecciona «Otros» cuando es un destino válido. Se puede elegir otro destino. Si falta «Otros» o se elimina esa categoría, se requiere una elección explícita. Si no queda otra categoría, se pide crear una antes de continuar. Una categoría vacía solo requiere confirmación.
- [x] **Verificar el traslado y la baja como una sola operación.** JavaFX permitió cancelar, aceptar «Otros» y elegir otro destino. Se cotejaron los 160 productos y los 49 vínculos modificados en una copia del catálogo. SQLite revirtió el traslado al forzar un fallo en la baja. En consola la baja sin destino sigue reservada para categorías vacías.

- [x] **Investigar «Categoría está bugueado».** En dos copias del catálogo se reprodujeron la selección automática de `categoria prueba`, los duplicados por mayúsculas o tildes y la pérdida de clasificación al borrar una categoría. Al cancelar la baja de Electricidad se conservaron sus 35 vínculos. Al confirmarla quedaron 35 artículos sin categoría y se conservaron los códigos y precios de los 160 productos. Volver a crear el nombre genera otra categoría con su propio ID.

**Auditoría del 22 de diciembre de 2026.** En la rama `feature/restar-monto-fijo`, la suite final aprobó 324 pruebas JUnit y 18 escenarios Cucumber con Java 21. La prueba de escritorio del JAR cotejó 160 productos de Marcelo en dos tamaños, consultó por nombre y código, conservó borradores de la edición individual y confirmó una resta por monto fijo. Los resultados del empaquetado y las pruebas de puesta en marcha están en [pruebas.md](pruebas.md#auditoría-del-paquete-de-prueba).

- [x] Auditar la resta por monto fijo y los cambios recientes de interfaz. Unificar la lectura de números con signo para los ajustes y dejar las pruebas de formato en el modelo. Verificar que el ZIP de prueba incluya el ejecutable, el JRE y el JAR, y que la carpeta de datos esté vacía.

- [x] **Aislar las pruebas que escriben en la base.** Cada prueba de precios abre su propia SQLite en memoria con el esquema de la aplicación. Se ejecutó la suite Gradle en una copia del proyecto con un catálogo de control que contenía `TEST_PRICE_001`. Su producto, historial y respaldo se conservaron byte por byte.
- [x] **Completar las pruebas de regresión para los arreglos de esta etapa.** La cobertura se amplió con casos de funcionamiento en SQLite. El 14 de diciembre de 2026 el responsable comiteó esta línea de trabajo en `v2` como `f2e70f2` («Tests de regresión») y se cerró la cobertura que faltaba.
  - [x] Alinear los códigos en H2. Los campos de producto e historial admiten códigos como texto sin el límite anterior de 13 caracteres. Una prueba confirma que ambos conservan un código de 22 caracteres con ceros iniciales.
  - [x] Ejecutar Cucumber con `./gradlew test`. Cada escenario usa SQLite en memoria con el esquema de la aplicación. Se actualizaron los escenarios para comprobar producto, precio, categoría, stock e historial a partir de datos persistidos. Los informes de esta tarea se generan en `build/reports/cucumber/`.
  - [x] **Cubrir paridad de esquema, respaldos, doble instancia y acentos.** `SchemaParityTest` compara las columnas de H2 con las de SQLite y deja declaradas las dos columnas extra del esquema de pruebas; `BackupRetentionTest` comprueba que la rotación conserva los 20 respaldos más recientes; `DoubleInstanceTest` verifica que dos conexiones al mismo catálogo leen solo lo confirmado y que el segundo escritor espera en lugar de corromper; `SearchValidationTest` comprueba «caño» con y sin mayúsculas y que «cano» no encuentre «caño».
- [x] **Proteger la entrega.** El script `build-windows.sh` arma el ZIP en una carpeta temporal con un JRE verificado por SHA-256 y una carpeta `data/` vacía. Se comprobaron el ZIP normal y el versionado con una base de control en la distribución anterior. También se comprobó que un JRE dañado se rechaza y el ZIP anterior se conserva.

- [x] **Revisar los ID en los flujos disponibles en desarrollo.** Se revisaron el alta, la búsqueda, la edición individual, la baja y el historial. Los códigos de barras se tratan como texto. La copia tiene códigos de 5 a 22 caracteres y seis empiezan con cero. Se comprobaron las referencias de categorías y movimientos. Quedan las comprobaciones del lector físico, la edición por lote y la reasignación de categorías en sus respectivas tareas.
  - [x] Revisar el recorrido en el código y probar el controlador y la consola con SQLite sobre una copia temporal del catálogo. Coincidieron los 160 códigos, nombres y precios. Se distinguieron dos códigos de prueba con distinto número de ceros iniciales y nombres parecidos. La edición y la baja afectaron solo al código elegido. El alta rechazó el duplicado y el código vacío; la edición rechazó un código desconocido.
  - [x] Al reutilizar un código, el producto nuevo empieza con su propio historial. Se verificó con un código con cero inicial en una copia del catálogo.
  - [x] La baja conserva los movimientos en el historial general, guarda el código original en la descripción y quita el vínculo con el producto dentro de la misma operación.
  - [x] Corregir el listado de productos en consola. La opción 3 muestra los códigos como texto. Se cotejaron las 160 filas con una copia del catálogo de Marcelo, incluidos los seis códigos con cero inicial.
- [x] **Revisar coherencia con la base real.** En una copia temporal, la búsqueda de JavaFX mostró el nombre y el precio de venta guardados para los 160 productos, incluidos los seis códigos con cero inicial y el artículo que figura con $0. La secuencia de un código conocido, uno desconocido y el conocido otra vez mostró el precio correcto en ambas consultas válidas y el aviso en la consulta desconocida. Se cotejaron las cuatro categorías y los 178 movimientos del historial, incluidas las 12 actualizaciones de precio y las dos entradas de stock. La única diferencia al abrir fue la prevista para el movimiento 11, que conserva su código original en la descripción y queda sin producto asociado. La copia pasó las comprobaciones de integridad y referencias. El lector físico y la presentación de «Precio sin asignar» se verifican en sus respectivos pendientes.
- [x] **Revisar operaciones que escriben en varios pasos.** Cubrir altas, bajas, cambios de precio con su historial, eliminación de categorías y movimientos de stock mientras ese flujo siga disponible. Probar qué pasa si falla el segundo paso. Usar una transacción donde haga falta guardar o revertir la operación completa.
  - [x] **Precio e historial.** Se guardan en una misma transacción. En una copia del catálogo se comprobó que un cambio exitoso actualiza solo el código elegido y que al rechazar el historial se conservan ambos precios y los movimientos previos.
  - [x] **Altas y bajas.** Crear o eliminar un producto o una categoría se guarda como una sola operación. Forzamos fallos en las cuatro operaciones sobre una copia de los 160 productos de Marcelo. Después de cada fallo comprobamos que los productos, las categorías y los movimientos coincidieran fila por fila con su estado anterior.
  - [x] **Stock en la versión vigente.** La cantidad y su movimiento se guardan juntos. En una copia del catálogo de Marcelo, una salida sobre stock cero conservó todos los datos. Una entrada válida y su posterior salida dejaron los dos movimientos esperados.
  - [x] **Referencias en SQLite.** Cada conexión de la aplicación activa las claves foráneas. Al abrir la copia se verificó que SQLite rechaza tanto un producto con categoría inexistente como un movimiento con producto inexistente.
    - [x] La apertura de la base v1 conservó los 160 productos, las categorías y los 178 movimientos. Solo cambió el movimiento 11: mantiene su código original en la descripción y queda sin producto asociado. La segunda apertura conservó todas las filas y la comprobación de referencias pasó.
- [x] **Revisar precisión y validación de los precios actuales.** Se comprobó el ingreso con coma, el cálculo con decimales y el guardado en Java y SQLite. Para estos casos alcanza el almacenamiento actual. Si un cálculo futuro requiere otro formato, evaluar el uso de centavos enteros.
  - [x] **Rechazar importes que no sean números finitos.** El alta y la edición rechazan NaN e infinito antes de guardar. JavaFX y la consola aceptan coma o punto decimal, conservan el cero y rechazan negativos e importes fuera de rango. En una copia de Marcelo los intentos inválidos conservaron los 160 productos y los 178 movimientos.
  - [x] **Comprobar los centavos al ingresar y guardar precios.** El alta y la edición aceptan hasta dos decimales y rechazan entradas ambiguas como `1.500`. La sugerencia de venta aplica redondeo decimal a centavos. Los 320 importes de la copia coincidieron con su visualización a dos decimales. Un costo de 10,01 y su venta sugerida de 15,02 se conservaron al reabrir la copia.
- [x] **Hacer que el catálogo abra desde una ubicación fija.** El fallo reproducido al iniciar desde otro directorio creaba un archivo nuevo con cero productos. Windows usa `%LOCALAPPDATA%\LumiVault\data` de la cuenta compartida del mostrador. Gradle sigue usando la copia del proyecto. El panel principal muestra la ruta activa.
- [x] **Probar el JAR como usuario común.** Desde dos directorios, con la instalación de solo lectura y una copia del catálogo recibido, se vieron los 160 productos, se guardó un precio y se recuperó al reabrir. Los respaldos quedaron junto a la base. Al faltar el catálogo o el permiso de escritura, el inicio informó el problema.
- [x] **Probar la restauración en una ubicación aparte.** SQLite crea y comprueba el respaldo antes de rotar las copias. Se restauraron los 160 productos de Marcelo, sus categorías y sus movimientos. El precio confirmado de 11.111 se recuperó aunque seguía en el WAL. Si falla el respaldo, la interfaz muestra un aviso y el catálogo sigue disponible.
- [x] **Probar compatibilidad con una base v1 ampliada de 160 a 162 productos.** En una copia temporal se dieron dos altas con la v1 entregada y se leyeron sus códigos y precios con la versión en desarrollo. La apertura conservó el esquema, todas las filas y el resultado de la comprobación de referencias.
- [x] **Revisar prácticas de código y aplicar las simplificaciones acordadas.**
  - [x] Pasar el producto, el precio de costo y el precio de venta al controlador mediante parámetros explícitos.
  - [x] Simplificar los pasos de Cucumber, separar las validaciones de stock y comprobar la búsqueda por nombre con el mismo filtro que usa la pantalla.
  - [x] Leer ambos precios anteriores y comprobar la existencia del producto en una sola consulta dentro de la transacción.
  - [x] **Corregir el alta por consola con categoría.** La consola usa la categoría existente del ID elegido. En una copia del catálogo de Marcelo se comprobó que el alta conserva su código, precio y categoría, que el ID 0 permite guardarla sin categoría y que un ID desconocido se rechaza.
  - [x] Simplificar los comentarios de `DatabaseConnection` en castellano y explicar la apertura y el respaldo del catálogo.
  - [x] Separar los respaldos en `CatalogBackup` y quitar `clearAllTables()`, que no tenía llamadas.
- [x] **Consultar por código usando el índice que ya existe.** La búsqueda del mostrador consulta SQLite por código exacto. Se verificó el uso del índice y se cotejaron los 160 productos de la copia de Marcelo, incluidos los códigos con ceros iniciales.

## Mostrador e interfaz

- [x] Ordenar «Productos elegidos» con identificación en dos líneas, precio alineado y contador junto al buscador.

- [x] Distinguir la edición individual por monto final del ajuste por lote y agrupar los controles de alcance, ajuste y revisión.

- [ ] **Revisar el aspecto y la legibilidad de toda la interfaz.** Buscar una presentación cuidada, con texto legible en el equipo del local y acciones fáciles de reconocer. La revisión de desarrollo ya cubrió las 14 pantallas principales en dos tamaños. Resta validar las fuentes, los iconos y el escalado del equipo del local.
  - [x] Aplicar al mostrador la revisión de Mili sobre el selector, la distancia a Buscar y la distribución del resultado. En JavaFX se cotejaron los 160 nombres e importes de una copia por código en paneles de 380 y 700 px, la recuperación del foco, el aviso de código desconocido y la búsqueda por nombre. La lectura de pie con el monitor del local sigue pendiente.
  - [x] Abrir listo para escanear, ofrecer ingreso manual por código o nombre y presentar el precio en una sección integrada de la ficha. Verificado en JavaFX con entradas de lector simuladas a dos anchos.
  - [x] Unificar botones, tablas y confirmaciones de baja en Administración, extender la ficha de Productos y presentar accesos y actividad de sesión en la portada.
  - Grupos propuestos para las siguientes ramas, a priorizar con Marcelo antes de implementarlos:
    1. Productos y Categorías. Recorrer búsqueda, selección, filtro por categoría y regreso. Revisar ambas tablas juntas en la hoja de estilos compartida.
    2. Alta y edición individual. Seguir la carga con lector, la vista previa que verá el cajero, la corrección de errores y el guardado de precio.
    3. Actualización por lote. Verificar que Marcelo reconozca el alcance y pueda comparar el precio anterior con el nuevo antes de confirmar.
    4. Stock y portada de Administración. Revisar entrada y salida, accesos según frecuencia real, actividad reciente y retorno al mostrador con foco en el lector.
  - Para cada grupo autorizado, crear su rama desde la versión integrada de `v2`. El responsable prepara los archivos, hace el commit, el push y el merge.
- [x] **Organizar el alta de productos y documentar el diseño.** Identificación y precios con vista previa en vivo, validación en línea y navegación secundaria con destino explícito. Las reglas compartidas están en [diseno.md](diseno.md).
- [x] **Equilibrar consulta y administración en el inicio.** JavaFX abre en el mostrador con foco en el código, nombre y precio grandes en el resultado y «Administrar» visible. Se revisó la presentación normal y angosta.
- [x] **Consultar precios por código y nombre en la misma pantalla.** Se cotejaron los 160 productos de una copia. La consulta devuelve el foco al código y limpia el resultado previo si el código es desconocido o falla la lectura.
- [x] **Unificar la presentación de resultados del mostrador con Productos.** La búsqueda por nombre muestra nombre, código y precio de venta en cada resultado, con el estilo compartido del catálogo.
- [x] **Organizar las clases de `view`.** El escritorio, la consola y la lectura de importes tienen paquetes propios. `view.Main` sigue siendo el punto de entrada.
- [x] **Decidir si la búsqueda por nombre debe encontrar «caño» al escribir «cano».** Se conserva la ortografía: en castellano la «ñ» es una letra distinta de la «n», así que «cano» no muestra «caño». La prueba de regresión quedó activa en `SearchValidationTest`.
- [x] **Eliminar todos los popups.** El error de apertura se muestra en la ventana principal. Los selectores de categoría y alcance son listas en el formulario. Se quitaron las ayudas flotantes y los menús contextuales. En JavaFX se verificó que, después de cancelar un alta, se puede volver al mostrador y consultar un código en la misma ventana.
  - [x] El alta, la edición del precio y la confirmación de baja de Productos se resuelven en la ventana principal. Se puede volver al listado, a Administración o al mostrador.
- [x] **Achicar `MainApp` y ordenar las vistas.** Mostrador, edición y ajuste ya tenían sus propias vistas. Se movieron el panel de Administración y su actividad a `AdministrationView`. `MainApp` queda a cargo del arranque, la ventana y la navegación. Se verificaron el regreso a la categoría seleccionada, la actividad de precios y stock y el foco del lector al volver al mostrador.
- [x] **Distinguir un producto sin precio de un código desconocido.** Se verificó «Precio sin asignar» con «interruptor x2 negro o blanco», que figura con $0.
- [x] **Mantener el stock como función secundaria.** El alta de JavaFX empieza con stock cero. Stock queda en una sección compacta debajo de los accesos principales de Administración, con el botón «Registrar movimientos». En una sola pantalla permite buscar por nombre o el comienzo del código, ver el stock actual y registrar una entrada o salida. Los resultados distinguen el nombre del código de barras, y el escaneo con Enter selecciona el producto. La consola conserva sus operaciones de stock. Un artículo agotado conserva el último precio registrado.
- [x] **Eliminar las estadísticas de Administración.** Se retiraron el resumen, los totales de productos, categorías, stock y valor del inventario, y la actualización de gráficos. Administración muestra los accesos de gestión y la actividad reciente.
- [x] **Incluir el icono de LumiVault en el ejecutable de Windows.** Se verificaron las siete resoluciones del logo dentro del recurso del `.exe`. La ventana JavaFX usa el mismo logo. Queda comprobar cómo se ve en el ejecutable y en un acceso directo nuevo en Windows.

## Administración de productos y precios

- [x] **Conservar los costos y cantidades de la base de Marcelo.** La entrega usa el catálogo vigente con los valores cargados por el comercio. Marcelo los actualizará desde la interfaz cuando corresponda.
- [x] **Cargar, consultar y editar el precio de compra por producto.** El alta ofrece un campo opcional y la ficha de Administración muestra el importe guardado cuando existe. «Editar por monto» abre directamente la venta y permite pasar a compra. Cada formulario guarda únicamente el precio elegido y conserva el stock. El alta solicita una categoría y admite el escaneo y el precio de venta pendiente.
- [x] **Mostrar el precio de compra en la tabla de Gestión.** Usar un guion (-) si falta y mantener solo la venta en el mostrador.
- [x] **Verificar la edición de precios con la compra desactivada.** En una copia de Marcelo, se cambió la venta desde JavaFX, se reabrió el catálogo y se cotejaron el costo, el stock y el historial.
- [ ] **Evaluar una opción general «Usar precio de compra» en Administración.** Queda postergada.
- [x] **Listar productos y editar un precio de venta en la misma ventana.** En Administración › Productos se puede buscar por nombre o código, seleccionar un artículo y guardar un precio mayor, menor o cero. Solo cambia el precio de venta. Se probaron la cancelación, la validación de importes y la reversión ante un fallo del historial.
- [x] **Aclarar qué producto se va a editar o eliminar.** El catálogo agrupa nombre y código y alinea los precios. La ficha muestra el artículo seleccionado y concentra sus acciones. «Agregar producto» sigue visible como acción general. «Eliminar producto» queda junto a «Editar precio». La confirmación reúne el nombre, el código y los botones en la misma ficha. Se verificaron la cancelación y la baja en una copia, y la ubicación del botón en ventana amplia y angosta.
- [x] **Permitir elegir varios productos desde la lista al actualizar precios.** La selección se mantiene al buscar por otros nombres o códigos.
- [x] **Agregar el ajuste por porcentaje a «Actualizar precios».** En Gestión de productos se puede aumentar o bajar el precio de venta del catálogo, de una categoría o de la selección. La compra y el stock se conservan.
- [x] **Sumar un monto fijo a productos elegidos.** Comparte la vista previa y confirmación del ajuste por porcentaje. Se verificó con pruebas SQLite y con una copia de los 160 productos de Marcelo, cotejada por código tras reabrir. En JavaFX se comprobó el selector en una ventana de 400 px, el regreso desde la vista previa, el rechazo de importes inválidos y la confirmación una sola vez.
- [x] **Permitir restar un monto fijo a productos elegidos.** «Monto fijo» acepta un importe positivo para sumar o uno negativo para restar, con coma o punto y hasta dos decimales. Rechaza cero y los resultados que dejarían la venta en cero o negativa. Comparte la vista previa, la confirmación y el control de cambios del catálogo con el ajuste por porcentaje. Se verificó con pruebas SQLite de suma, resta, historial, fecha y persistencia, y con una copia del catálogo de Marcelo.
- [x] **Mostrar el efecto del cambio antes de guardar.** La vista previa identifica el alcance, los importes anteriores y nuevos, y los artículos sin precio omitidos. La confirmación se aplica una sola vez. Si un precio o una categoría cambiaron desde la vista previa, o si falla una escritura, se revierte todo el lote junto con su historial.
- [x] Impedir que una vista previa aplique un ajuste a un producto de reemplazo. Con dos conexiones se verificó que reutilizar el código con el mismo nombre, precio y categoría invalida el lote, conserva el historial y permite confirmar una vista previa nueva.
- [x] Detectar si un artículo omitido por estar sin precio recibe un precio antes de confirmar. Con dos conexiones se verificó que se conserva el precio asignado por la otra instancia, se cancela todo el lote y una nueva vista previa incorpora ese artículo.
- [x] Simplificar el guardado del lote con el esquema de CatalogCommand y compartir el registro de cambios de precio.
- [x] Simplificar la pantalla del ajuste por porcentaje y verificar que mantenga el flujo de selección, vista previa y confirmación. La vista separa la elección de productos y el modelo separa la lectura del porcentaje y el cálculo del precio por artículo.
- [x] **Verificar los códigos en la edición por lote.** Verificado en JavaFX con una copia de Marcelo y con pruebas SQLite para códigos parecidos y ceros iniciales. Se comprobaron los tres alcances, la persistencia tras reabrir y la reversión ante un fallo al guardar el historial.
- [x] **Definir y probar el redondeo del ajuste por porcentaje.** Se redondea al centavo más cercano y el medio centavo se redondea hacia arriba. Una baja debe ser menor al 100 % y ningún precio asignado puede pasar a cero por redondeo.
- [x] **Evaluar si conviene deshacer el último ajuste masivo.** Se descartó agregar un botón de deshacer. La vista previa permite volver al ajuste o cancelar antes de confirmar y, si hace falta corregir, se puede aplicar otro ajuste.
- [x] **Guardar la fecha del último cambio del precio de venta.** Conservar el precio aunque el artículo lleve tiempo agotado. Mostrar la fecha debajo del importe en la celda de venta de Gestión de productos; la consulta con lector debe seguir mostrando el precio sin agregar ruido. Actualizar la fecha cuando cambie efectivamente el precio de venta, incluso por lote. Conservar la fecha al importar la base o editar solo el costo. En una copia se verificaron los 160 productos históricos sin fecha al migrar, la fecha en la tabla tras editar, el ajuste por lote y la persistencia al reabrir.

## Categorías

### Gestión en la misma ventana

- [x] **Permitir renombrar categorías** conservando el ID y los productos vinculados. Aplicar la misma comparación de nombres que en el alta, excluyendo la propia categoría. Comprobar que el nuevo nombre aparezca en las listas y en el alta después de reabrir.
- [x] Renombrar `categoria prueba` a **Ferretería y repuestos** en el catálogo de desarrollo. Se conservó el ID y se cotejaron los 13 vínculos actuales, los 163 productos y los 512 movimientos. La referencia v1 tiene 14 productos en esa categoría.
- [ ] Al entregar, aplicar el nombre **Ferretería y repuestos** al catálogo vigente del local si todavía figura como `categoria prueba`. Verificar la cantidad vinculada antes y después.
- [x] **Permitir cambiar la categoría de un producto existente**, incluso si quedó sin categoría. Verificar por código que se conserve su precio e historial y que solo cambie el vínculo elegido.
- [x] **Reunir la lista y las acciones en la misma pantalla.** Mostrar nombre, cantidad y acceso a los productos de cada categoría. Dar menos espacio al ID, reducir el espacio vacío, revisar los iconos y quitar protagonismo a Eliminar. Al terminar o cancelar, volver a la gestión de categorías.
- [x] **Revisar los mensajes y las confirmaciones.** Avisar en castellano cuando el nombre esté vacío y permitir corregir el texto tras un error. Conservar el aviso de duplicado y la confirmación con el nombre y la cantidad de productos. «Otros» aparece como destino inicial cuando está disponible. Se verificaron la cancelación y la reversión ante un fallo de la baja en una copia del catálogo de Marcelo.


## Pruebas en el local y entrega

### Con el equipo del local

- [x] Corregir el flujo de lecturas consecutivas. El mostrador usa un campo de texto que queda listo después de cada Enter. Se probaron cuatro entradas con teclado en Linux, incluidas una desconocida y una sin precio, además del regreso desde el ingreso manual.
- [x] Confirmar en Windows que el acceso directo abre el catálogo, que se generan respaldos y que la resta de $0,10 a dos productos persiste tras cerrar y volver a abrir. Verificación informada por el responsable.
- [x] El responsable confirmó en su prueba de Windows que puede escanear varios productos seguidos sin tocar el mouse ni el teclado y que el acceso directo muestra el icono.
- [ ] **Probar el lector físico del mostrador.** Comprobar que el mostrador abra listo para escanear, que reciba dos códigos consecutivos y que muestre el aviso correcto ante un código desconocido. Verificar la consulta y el alta con lector.
- [ ] **Medir los tiempos en el equipo del local.** Medir desde el escaneo hasta que aparezca el precio y comprobar si hay demoras perceptibles al guardar un precio y regresar al mostrador.
- [ ] **Verificar la interfaz en dos tareas reales.** El padre consulta varios precios seguidos. Marcelo entra a Administración, cambia un precio y vuelve al mostrador. Comprobar la legibilidad en la pantalla del negocio.
- [ ] **Comprobar los iconos en Windows 10 Pro.** Revisar el ejecutable, la ventana y los controles corregidos.

### Al instalar la v2

Seguir la [guía de actualización](INSTRUCCIONES-WINDOWS.txt) con el catálogo vigente de Marcelo.

- [x] **Separar la guía de instalación del README público.** El README explica cómo ejecutar y probar el proyecto clonado en Windows y Linux. El ZIP trae `INSTRUCCIONES-WINDOWS.txt` junto al ejecutable, con las rutas para instalar, copiar el catálogo y crear el acceso directo.
- [x] **Crear la carpeta del catálogo en el primer arranque.** Si falta el archivo, la ventana guía la copia y permite volver a intentar. En JavaFX se comprobó que se crea solo la carpeta, se informa si una carpeta ocupa el lugar del archivo, se conserva un archivo inválido y se vuelve al lector después de copiar el catálogo de Marcelo. Queda probar el botón «Abrir carpeta» con el Explorador de Windows del local.
- [ ] **Respaldar el catálogo con v1 cerrada y copiarlo a v2.** En la cuenta habitual del mostrador, abrir la carpeta de destino desde v2, copiar los archivos respaldados y pulsar «Volver a intentar». Si el destino ya contiene un catálogo, verificar cuál está vigente antes de reemplazarlo.
- [ ] **Repetir la prueba de migración con el ejecutable final de Windows sobre un duplicado del catálogo vigente.** Usar el total real de ese día. Cotejar por código todos los productos, precios y categorías, incluidos los nuevos. Verificar el historial y comprobar que cada diferencia coincida con un cambio acordado para la migración. Conservar el respaldo previo y comprobar que se pueda recuperar en una ubicación aparte.
- [ ] **Comprobar el guardado y el acceso directo con la cuenta habitual de Windows 10 Pro.** Confirmar que el acceso directo abra el catálogo esperado y muestre su ruta en el panel principal. Verificar con la copia de prueba que se pueda cambiar un precio y volver a verlo tras cerrar y reabrir con permisos de usuario común. La causa exacta del error de permisos de la instalación anterior sigue por confirmar.

## Ideas postergadas y alcance

- **Impresión y exportación.** Marcelo indicó que consultar los precios en pantalla le alcanza. Tampoco pidió seguimiento de disponibilidad.
- [ ] **Última prioridad, muy baja: evaluar diseño adaptable.** Estimar el esfuerzo para que la interfaz se acomode a distintas resoluciones y tamaños de ventana, después de validar la pantalla que usan en el local.

## Ideas archivadas fuera del plan

- Agrupar productos según cuánto fluctúa su precio. Sin trabajo previsto.
