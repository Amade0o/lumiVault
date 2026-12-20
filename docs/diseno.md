# Diseño de LumiVault

Esta guía reúne los acuerdos de diseño. El alcance, el orden y el estado de cada funcionalidad se siguen en [pendiente.md](pendiente.md).

## Dos personas, dos tareas

El padre de Marcelo atiende el mostrador. Tiene que poder escanear, leer el precio y atender al siguiente cliente sin tocar el mouse. Marcelo mantiene el catálogo. Antes de guardar tiene que poder reconocer el artículo, entender qué va a cambiar y corregirse. Usar castellano cotidiano, trato adulto y verbos concretos como «Guardar precio».

## Mostrador y navegación

- Abrir en el mostrador con el foco en el código. Admitir lector, teclado y búsqueda por nombre. Mostrar ambos modos como un interruptor con las dos opciones visibles y la activa reconocible.
- Dar el mayor peso al nombre y al precio de venta en pesos argentinos. Mostrar el código como referencia y respetar los ceros iniciales. Distinguir «Precio sin asignar» de un código desconocido. Ante un error, retirar el resultado anterior.
- Mantener «Administrar» visible arriba a la derecha y ofrecer desde allí el regreso al mostrador. Evitar accesos duplicados a la búsqueda. Un botón de regreso local indica el destino, queda a mano y tiene menor peso que guardar.
- Mostrar los errores de arranque, las opciones de selección y la información de los productos en la ventana principal. Resolver consultas, altas, ediciones, bajas, errores y confirmaciones en una ventana. Permitir volver o cancelar sin escribir en el catálogo. Conservar filtro y selección cuando corresponda. Al regresar al mostrador, recuperar el foco del lector.

## Criterios de la revisión de Mili

El padre de Marcelo lee el precio de pie y busca por nombre él mismo cuando falta la etiqueta. En el mostrador, separar la elección del modo de la carga del dato. Mantener juntos la etiqueta, el campo y Buscar. Dimensionar la entrada para que se lean los códigos largos del catálogo. En una ventana más ancha, el botón sigue junto al campo.

Cada resultado identifica un solo artículo. Agrupar el nombre completo y el código sobre blanco y ubicar el precio en un recuadro gris a la derecha. Si falta ancho, pasar ese recuadro debajo de la identificación. Mantener el importe fácil de localizar de una consulta a la siguiente. Los avisos ocupan el espacio del resultado y retiran la ficha previa. Validar la lectura de pie a la distancia y al escalado reales del local.

Para futuras vistas, agrupar por tarea antes de aumentar tamaños de letra. Limitar el recorrido entre un campo y su acción y conservar la misma disposición para datos equivalentes. En una tabla, la alineación de columnas ya permite comparar importes entre artículos. La ficha de lectura individual y la tabla de gestión cumplen funciones distintas.

## Administración

- Identificar el menú con el título «Administración» y mostrar el nombre y código del producto al abrir «Editar precio». Ofrecer dos botones, «Precio de venta» y «Precio de compra». Cada uno abre un formulario con el importe actual y un solo campo de edición. Si se abre una acción desde un listado por categoría, nombrar esa categoría en el botón de regreso.
- En Productos y Stock, buscar por nombre o por el comienzo del código. Si el código es exacto, mostrar solo ese producto. Conservar el filtro de categoría cuando esté activo.
- En Productos, separar las acciones sobre el catálogo de las acciones sobre la selección. «Agregar producto» pertenece al listado. Para editar o eliminar, mostrar nombre, código y precio del producto elegido. Colocar «Eliminar producto» junto a «Editar precio» en la ficha seleccionada, con un borde discreto. En la confirmación, poner Cancelar y Eliminar junto al nombre y código del producto. Enfocar Cancelar al abrir y destacar en rojo la confirmación final.
- Ordenar el alta según la carga real. Primero código, nombre y categoría, después precio de venta. Mostrar el avance con indicadores sencillos. Enter desde el lector lleva al nombre. Mantener visibles las etiquetas, validar mientras se escribe y conservar la carga tras un error. La vista previa refleja el nombre, código y precio que se verán en el mostrador.
- Dar menor peso a los datos secundarios y desplegarlos a pedido. La compra es opcional. Tiene un bloque discreto en el alta, con un campo que se abre a pedido. En la tabla de Gestión, alinear ambos importes a la derecha, destacar la venta y mostrar un guion (-) cuando falte la compra. El mostrador muestra únicamente la venta. La ficha de Administración muestra el precio de compra si está asignado. La venta puede quedar sin asignar. Debajo de Productos y Categorías, Administración muestra una sección compacta de Stock con el botón delineado «Registrar movimientos». Su pantalla indica cómo usar el lector y muestra el nombre primero y el código de barras rotulado debajo, con color uniforme mientras la búsqueda está vacía. Al escribir, resalta solo el prefijo que coincide con el código. Al escanear un código completo con Enter, selecciona el artículo y muestra su stock. El registro de entradas y salidas requiere elegir la acción y la cantidad. Administración conserva los accesos de gestión y la actividad reciente. El resumen estadístico, los totales del inventario y los gráficos se eliminaron. Un producto agotado conserva su último precio. En Gestión de productos, mostrar la fecha del último cambio debajo del importe de venta, alineada a la derecha, en texto secundario y solo cuando esté registrada.
- En Gestión de productos, «Actualizar precios» pide primero el alcance (productos elegidos, una categoría existente o todo el catálogo). La lista conserva las marcas al cambiar la búsqueda. La vista previa muestra el alcance, los importes anteriores y nuevos y los artículos sin precio que se omiten. Desde ahí se puede volver al ajuste, cancelar o confirmar. Un porcentaje negativo baja la venta y uno positivo la aumenta. Con «Productos elegidos», un selector muestra «Porcentaje» y «Monto fijo». Porcentaje está seleccionado inicialmente. Monto fijo suma el mismo importe a cada producto con precio. Evitar menús por cada variante.
- En Categorías, mostrar el nombre y la cantidad de productos en la tabla y dejar el ID fuera de la vista. «Ver productos» abre el listado filtrado con el nombre de la categoría en el título y una búsqueda limitada a sus productos. «Volver a Categorías» recupera la selección. «Cambiar categoría» se ofrece desde la ficha del producto. Dar menos protagonismo a Eliminar y ubicar la confirmación y Cancelar junto al nombre de la categoría. Al borrar, explicar qué artículos se trasladan y permitir elegir el destino con «Otros» como opción inicial cuando esté disponible. Al renombrar una categoría usada, conservar sus productos.

## Lenguaje visual compartido

Mantener la estética sobria del negocio: fondo neutro, superficies blancas, verde oscuro para precio, foco y acción principal. Usar tamaño, peso, alineación y espacio para distinguir título, dato principal y detalle. Usar texto además del color para indicar selección, error o progreso. Reservar el rojo para errores o acciones destructivas. Los iconos deben ser legibles en Windows y acompañar los rótulos. En Administración, Productos, Categorías y Stock usan trazos dibujados en JavaFX para que su apariencia no dependa de una fuente de emoji.

Todas las tablas comparten encabezados, espaciado, selección y contraste desde `styles/catalog-table.css`. Alinear los importes a la derecha y dejar el código en segundo plano. Una fila con nombre y código necesita más altura que una categoría de una línea. Revisar todos los lugares que usan el componente al cambiar un estilo común.

Guiar el recorrido con foco visible, orden de teclado natural y mensajes cerca del campo. Usar transiciones breves que acompañen una acción sin demorar el escaneo. En ventanas angostas, apilar la vista previa, permitir desplazamiento y mantener accesibles Guardar y Cancelar. Priorizar la resolución y el escalado reales del local.

## Cómo revisar una pantalla

Recorrer con una copia del catálogo dos tareas completas: consultar varios precios seguidos y entrar a Administración, cambiar un dato y regresar al mostrador. Probar teclado, cancelación, código desconocido, importe inválido, nombres largos y ventana angosta. Las comprobaciones del lector físico y del escalado de Windows están en [pruebas.md](pruebas.md).
