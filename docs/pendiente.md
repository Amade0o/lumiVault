# Pendientes de LumiVault

Cada casilla indica el estado de una tarea: `[ ]` pendiente o `[x]` finalizada y verificada. Marcelo carga los productos y sus precios de venta. Su padre, de sesenta y pico de años, usa el programa el 99 % del tiempo para consultar precios en el mostrador. Antes los buscaba en papel y se confundía. El criterio para decidir qué agregar o quitar es que él pueda escanear y leer el precio correcto al instante, y que Marcelo pueda mantener el catálogo con comodidad. Hay seis meses de carga real que preservar.

El responsable del proyecto es estudiante avanzado de Computación en la UNRC. Quiere poder entender y mantener cada cambio. Antes de intervenir, explicar qué se propone y esperar su indicación. Los commits quedan a su cargo.

## Organización del trabajo

- [x] Agregar casillas a las tareas documentadas y registrar en AGENTS.md la doble revisión, el marcado automático al finalizar y la consulta antes de empezar otra tarea.
- [x] Unificar los pedidos, las propuestas y el seguimiento en este archivo.
- [x] Registrar para los próximos chats cómo contrastar los cambios con la base que Marcelo cargó con la v1.
- [x] Crear la rama local `v2` desde `main` y documentar en AGENTS.md cómo crear e integrar las ramas de arreglos.

## Orden de trabajo acordado

1. [x] **Marcar la versión final 1 en GitHub.** El 7 de diciembre de 2026 se verificó que el tag publicado `v1.0` apunta al commit `142b8ac` («Botones de menu mas grandes»), la entrega a Marcelo.
2. [x] **Cargar la base de Marcelo en una copia de trabajo del programa.** El 7 de diciembre de 2026 se abrió la copia en `../Trabajo-Marcelo/data/lumivault.db` con el JAR del ZIP entregado. Para volver a abrirla en consola desde el repositorio, usar `cd ../Trabajo-Marcelo` y luego `java -jar lumiVault.jar console`. Se cotejaron los 160 productos por código, nombre, categoría y precio de venta, incluidos seis códigos con cero inicial. Después de las consultas, la copia y sus respaldos coincidieron byte por byte con el original en `../ULTIMA BASE DE DATOS/data/lumivault.db`. La copia de trabajo queda fuera del repositorio y del paquete distribuible.
   - [x] **Depurar con los datos de Marcelo desde `./gradlew run`.** El proyecto usa su propia copia persistente en `data/lumivault.db`, ignorada por Git. Se verificaron los 160 productos y las cuatro categorías. La base de desarrollo anterior (tres productos) quedó en `data/antes-de-marcelo.db`. El archivo recibido de Marcelo queda reservado como original.
3. [ ] **Esperar la indicación del responsable para iniciar la revisión de bugs y errores.** En esa etapa, revisar la lista de fiabilidad de abajo, documentar qué se pudo reproducir, el impacto en el negocio y el arreglo más simple. Acordar las correcciones importantes y probarlas en una copia antes de avanzar a funcionalidades.
4. [ ] **Implementar los cambios del negocio** después de los arreglos prioritarios. Al entregar, partir de una copia reciente para conservar también los productos y precios cargados por Marcelo mientras se hacía el trabajo.

## Fiabilidad y prácticas de código · revisión futura

- [ ] **Prioridad alta: analizar todos los posibles errores de ID.** Seguir el ID de producto de punta a punta en el alta con lector y a mano, la búsqueda, la edición individual o por lote, la baja y el historial. Tratar los códigos de barras como texto. Probar duplicados, vacíos, desconocidos, escaneos consecutivos y productos con nombres parecidos. La copia tiene códigos de 5 a 22 caracteres y seis que empiezan con cero. Revisar también los ID de categorías y movimientos y sus referencias al reasignar o eliminar registros.
- [ ] **Revisar coherencia con la base real.** Comparar el producto y el precio que muestra el programa con lo guardado para ese código. Revisar referencias de categorías y movimientos, el artículo con precio cero y los datos históricos. Hay 12 actualizaciones de precio y dos entradas de stock; el movimiento 11 apunta a un producto ausente. Definir qué conservar en el historial operativo manteniendo disponible la copia original.
- [ ] **Revisar operaciones que escriben en varios pasos.** Cubrir altas, bajas, cambios de precio con su historial, eliminación de categorías y movimientos de stock mientras ese flujo siga disponible. Probar qué pasa si falla el segundo paso. Usar una transacción donde haga falta guardar o revertir la operación completa.
- [ ] **Revisar precisión y validación de precios.** Comprobar cálculos con decimales, ingreso con coma y representación en Java y SQLite. Evaluar centavos enteros si hace falta cambiar el almacenamiento. Verificar que se pueda editar el precio de venta con el costo desactivado.
- [ ] **Resolver el error al guardar en Windows 10 Pro con usuario común.** Averiguar desde dónde se abre la aplicación y dónde intenta escribir. Elegir una carpeta estable con permiso de escritura para la base y los respaldos. Probar en Windows que sea posible modificar un precio, cerrar y volver a ver el cambio sin abrir como administrador.
- [ ] **Probar respaldo, restauración y migración.** Recuperar una copia en una ubicación aparte y comparar códigos y precios. Verificar que una actualización abra el catálogo correcto y que cada diferencia con la copia de origen corresponda a un cambio previsto.
- [ ] **Revisar las prácticas de código y las decisiones que dificultan el mantenimiento.** Cuando se autorice la revisión, listar qué vale la pena corregir, qué problema concreto causa y cuál sería el arreglo más simple. Priorizar fiabilidad, evitar lógica enredada y probar los casos críticos con SQLite. Al tocar la interfaz, separar la consulta, la edición de productos y la actualización de precios que hoy concentra `MainApp` en componentes JavaFX chicos donde facilite entender el código.
- [ ] **Optimizar donde afecte al comercio.** Comprobar cuánto tarda en aparecer el precio después de un escaneo y si hay demoras al buscar, cargar o actualizar productos. Priorizar las esperas que se noten en el mostrador.

## Mostrador e interfaz

- [ ] **Revisar el aspecto y la legibilidad de toda la interfaz.** Buscar una presentación cuidada, con texto legible en el equipo del local y acciones fáciles de reconocer. Comprobarla con dos tareas reales: el padre consulta varios precios seguidos y Marcelo entra a administrar, cambia un precio y vuelve al mostrador.
- [ ] **Equilibrar consulta y administración en el inicio.** Dejar el lector listo al abrir y mostrar automáticamente el nombre y el precio de venta en grande al escanear. Dar espacio al resultado y a la búsqueda manual. El campo del lector debe ocupar solo lo que necesita. Mantener «Administrar» visible desde el inicio y cómodo de usar.
- [ ] **Mantener el lector para consultar y cargar productos.** Permitir también consultar por código escrito o por nombre. Después de cada consulta, recuperar el foco para el siguiente escaneo. Ante un código desconocido, quitar el precio anterior y mostrar un mensaje claro.
- [ ] **Eliminar todos los popups.** Hacer las búsquedas, listas, altas, ediciones, selecciones, confirmaciones y mensajes de error dentro de una misma ventana. Comprobar que se pueda cancelar y volver a escanear sin perderse en la navegación.
- [ ] **Distinguir un producto sin precio de un código desconocido.** Al escanear un artículo existente con precio cero o vacío, mostrar «Precio sin asignar». Probarlo con «interruptor x2 negro o blanco», que figura con $0.
- [ ] **Retirar el stock del uso diario.** Quitar cantidades, altas con stock inicial y acciones de entrada y salida. Si un artículo se agota, conservar el último precio registrado. Marcelo prescinde de estados «disponible», «agotado» o «pedido».
- [ ] **Eliminar el monto total del inventario** y las estadísticas que dependen del stock.
- [ ] **Mejorar la sección de resumen.** Decidir qué información merece ese espacio según lo que Marcelo y su padre consultan, y cómo integrarla con el nuevo inicio.
- [ ] **Crear o corregir los iconos.** Verificar el icono del ejecutable, el de la ventana y los que se ven mal en los controles, en Windows 10 Pro.

## Administración de productos y precios

- [ ] **Limpiar los costos y cantidades heredados en la copia operativa.** Hay 13 productos con costo distinto de cero y otro con cantidad distinta de cero. La versión actualizada debe arrancar con esos valores limpios, preservando los productos, los códigos, los precios de venta y su historial.
- [ ] **Dejar el precio de compra opcional, vacío y desactivado al inicio.** Propuesta: una opción «Usar precio de compra» en Administración. Si Marcelo la activa en el futuro, aparece el campo en la edición del producto. Hasta entonces, el alta, la lista y la actualización de precios muestran únicamente los datos que usa el comercio.
- [ ] **Permitir elegir productos desde una lista al actualizar precios.** Permitir escanear un artículo o buscar y seleccionar uno o varios en la lista. Para una corrección individual, permitir ingresar directamente el nuevo precio de venta, mayor o menor que el anterior.
- [ ] **Agregar el botón «Actualizar precios por porcentaje».** Aplicarlo al precio de venta. Marcelo suele aumentar precios y necesita tres alcances: todo el catálogo, una categoría existente o varios productos elegidos de la lista. Si se excedió en un aumento, permitir bajar el porcentaje sobre la selección o corregir el precio individual a mano.
- [ ] **Ofrecer el ajuste por monto fijo sobre una selección explícita.** Propuesta para sumar o restar pesos a uno o varios productos sin tener que reorganizar ni modificar una categoría entera.
- [ ] **Mostrar el efecto del cambio antes de guardar.** Vista previa en la misma ventana con cantidad de artículos, precio anterior y precio resultante. En los ajustes relativos, omitir los productos sin precio e indicar cuántos se omitieron. Impedir resultados negativos y una segunda aplicación accidental por doble clic. Guardar el lote completo y su historial en una sola transacción.
- [ ] **Definir y probar una regla única de redondeo.** Se propone redondear el cálculo al centavo más cercano. Marcelo decide el redondeo al cobrar. Queda abierta la conveniencia de permitir deshacer el último ajuste masivo además de la vista previa.
- [ ] **Guardar la fecha del último cambio del precio de venta.** Conservar el precio aunque el artículo lleve tiempo agotado. Mostrar la fecha únicamente al abrir su detalle en Administración; la consulta con lector debe seguir mostrando el precio sin agregar ruido. Actualizar la fecha cuando cambie efectivamente el precio de venta, incluso por lote. Conservar la fecha al importar la base o editar solo el costo. Para productos históricos sin fecha confiable, dejarla sin informar.

## Categorías

- [ ] **Reproducir el problema anotado como «Categoría está bugueado»** durante la futura revisión. Comprobar por separado el caso conocido en el que, al borrar una categoría, sus productos quedan sin categoría.
- [ ] **Resolver la eliminación de categorías con productos.** Propuesta: informar cuántos artículos están afectados, elegir una categoría de destino en la misma ventana y confirmar reasignación y baja juntas.
- [ ] **Retirar `categoria prueba` después de repartir sus 14 productos.** Mantener las otras tres categorías creadas por Marcelo. Propuesta de reparto con los nombres que figuran en la copia:
  - [ ] **Iluminacion (1):** lampara 20w fria candela.
  - [ ] **Electricidad (4):** termica bipolar c16 stitch, termica bipolar c25 sica, toma jeluz 10a, protector de tension celeste.
  - [ ] **Otros (7):** bateria alcalina ultra action 9v sica, pila 2023, piloa a27, 4134a fluido refrigerante, belnet aerosol, destornillador ja, destornilladores ja.
  - [ ] **A confirmar (2):** «protector» podría ir a Electricidad y «forzador tangencial» a Otros. Confirmar el uso con Marcelo. Mantener separados los dos destornilladores, que tienen códigos distintos.
  - [ ] Antes de retirar la categoría, cotejar los códigos y precios de los 14 productos reasignados. Las pilas ya figuran en Otros en el catálogo de Marcelo.

## Ideas postergadas y alcance

- **Productos que cambian poco.** En la entrevista surgió analizar cuáles aumentan más seguido y agrupar los que fluctúan poco. Se consideraron una subcategoría elegida por Marcelo y la posibilidad de automatizarla. Preocupa que mantener esos grupos o entender por qué se excluyó un producto complique una tarea sencilla. Por ahora alcanza con seleccionar productos en la lista. La agrupación y su automatización quedan postergadas.
- **Impresión y exportación.** Marcelo indicó que consultar los precios en pantalla le alcanza. Tampoco pidió seguimiento de disponibilidad.
- [ ] **Última prioridad, muy baja: evaluar diseño adaptable.** Estimar el esfuerzo para que la interfaz se acomode a distintas resoluciones y tamaños de ventana, después de validar la pantalla que usan en el local.
