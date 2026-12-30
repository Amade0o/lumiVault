# Qué debe poder hacer el negocio

Estos resultados sirven para revisar cambios con `./gradlew test`. Las pruebas automáticas usan productos inventados y bases temporales.

| Situación | Resultado esperado |
|---|---|
| El padre consulta dos códigos parecidos, uno desconocido y vuelve a consultar el primero | Cada código conocido devuelve su propio nombre y precio. El desconocido queda sin resultado. Un producto de precio cero sigue siendo identificable. |
| Busca por parte del nombre | Encuentra las coincidencias aunque escriba en mayúsculas o con espacios alrededor. La «ñ» y la «n» son distintas: «cano» no encuentra «caño». |
| Marcelo ingresa un precio | Puede usar coma o punto decimal. Un precio negativo, un valor ambiguo o fuera de rango se rechaza antes de guardar. |
| Actualiza precios elegidos con porcentaje o monto fijo | El porcentaje y el monto fijo aceptan coma o punto con hasta dos decimales. Un monto positivo suma y uno negativo resta solo a los productos elegidos con precio. El monto fijo rechaza cero y los ajustes que dejan la venta en cero o negativa. |
| Crea una categoría, carga un producto y cambia su precio | Al reabrir, el producto conserva código, categoría y último precio. El historial registra la edición. |
| Una escritura falla o se repite un alta | Los productos, precios y movimientos anteriores se conservan. Una salida de stock rechazada tampoco agrega historial. |
| Intenta eliminar una categoría | Si tiene productos, requiere un destino válido. JavaFX propone «Otros» cuando está disponible. La baja y el traslado se guardan juntos y conservan los códigos, precios e historial. Al cancelar o fallar, se conservan también los vínculos. |
| Reutiliza el código de un producto retirado | El historial general conserva el código original y el artículo nuevo empieza su propio historial. |
| Abre una base anterior donde falta el producto de un movimiento | La apertura conserva el movimiento con el código original. Reabrir vuelve a dar el mismo resultado. |
| Restaura un respaldo después de confirmar un precio | El catálogo restaurado contiene el último precio confirmado al hacer el respaldo, incluso con otra conexión abierta. Si falla el respaldo, el catálogo sigue disponible y hay un aviso. |

La prueba en el mostrador incluye el lector físico, el foco de la ventana, la legibilidad del precio y el acceso directo en Windows con la cuenta habitual. Los casos automatizados de consulta ejercitan la misma búsqueda que usa la pantalla.

## Checklist manual del mostrador

Usar una copia del catálogo para las pruebas que guardan datos.

- [ ] Abrir la aplicación con el acceso directo. Escanear dos productos seguidos sin tocar el mouse ni usar Tab. Después escanear un código desconocido y volver a uno válido. El campo debe quedar vacío y enfocado tras cada Enter.
- [ ] Elegir «Escribir código» e ingresar un código con cero inicial. Probar con Enter y con «Buscar». Verificar que aparezca el producto correcto.
- [ ] Después de un producto conocido, consultar un código inventado. Debe aparecer el aviso y desaparecer el precio anterior. Escanear luego un código válido.
- [ ] Consultar el código `7798130022094` en la copia recibida. Debe aparecer «interruptor x2 negro o blanco» con «Precio sin asignar».
- [ ] Abrir «Buscar por nombre». Buscar un fragmento de nombre, elegir un resultado con «Ver precio» o con el teclado y comprobar que se recupere el foco en «Escaneá el producto» para el siguiente escaneo. Probar también una búsqueda sin resultados y volver con Escape o «Volver al lector».
- [ ] Entrar en «Administrar». En la copia, escanear un código durante un alta y probar un cambio de precio. Usar «Volver al mostrador» arriba a la derecha. Consultar el producto y verificar el precio guardado y el foco del lector.
- [ ] Achicar y maximizar la ventana en el equipo del local. Probar un nombre largo y verificar que los botones, el resultado y la navegación sigan accesibles. Hacer una pasada con el escalado habitual de Windows.

## Checklist manual de Productos

Usar una copia del catálogo para cambiar precios.

- [ ] Probar el alta con lector y con código escrito. Confirmar que Enter desde el código pase al nombre, que la categoría requiera una elección y que el precio de venta vacío deje el producto sin precio asignado.
- [ ] Probar «Volver a Productos» y «Cancelar» con el formulario completo. Confirmar que la lista conserve el filtro al regresar y que el producto se guarde únicamente al confirmar «Guardar producto».
- [ ] Activar «Ingresar precio de compra» para un alta. Comprobar que la siguiente alta vuelva a ofrecer el campo oculto.

- [ ] Abrir Administración › Productos. Buscar parte de un nombre y, por separado, escanear un código con cero inicial. Confirmar que el listado muestre el artículo esperado y que la ficha coincida con la fila seleccionada.
- [ ] En una copia, seleccionar un producto y pulsar «Eliminar producto». Verificar el nombre y el código en la confirmación, cancelar y comprobar que siga en el catálogo.
- [ ] Elegir «Editar por monto». Comprobar que se abra la venta con el importe seleccionado. Pasar a «Editar precio de compra» y volver a venta para comprobar que conserva lo escrito. Escribir un importe, cancelar y comprobar que se conserve el precio anterior. Guardar una compra y verificar que la venta permanezca igual.
- [ ] Probar un importe inválido y luego guardar uno válido con coma. Comprobar que el aviso quede en la misma ventana y que el precio guardado aparezca en el listado y en el mostrador.
- [ ] Volver a abrir el programa y consultar el producto editado. Verificar que conserve el precio. En una ventana angosta, comprobar que «Guardar precio» y «Cancelar» sigan accesibles.

### Ajuste por porcentaje y monto fijo

- [ ] Marcar dos productos usando búsquedas distintas, incluido un código con cero inicial. Cambiar la búsqueda y comprobar que ambos sigan en la vista previa. Volver al ajuste y cancelar. Verificar que el catálogo no cambie.
- [ ] Ajustar una categoría con un porcentaje negativo y probar un aumento sobre todo el catálogo. Cotejar por código la vista previa, el listado y el historial después de confirmar. Verificar que se omitan los productos sin precio y se conserven el stock y la compra.
- [ ] En «Productos elegidos», elegir «Monto fijo». Sumar un importe con coma y luego restar con un importe negativo. Comprobar que la vista previa anuncie «+$…» o «-$…», que solo cambien los productos elegidos con precio y que tras confirmar se conserven el stock, la compra, la fecha y el historial. Probar un monto que deje el precio en cero o negativo y verificar que se rechace antes de guardar.

### Revisión visual de JavaFX

- [ ] En Administración, verificar que los iconos de Productos, Categorías y Stock aparezcan al entrar y al volver desde cada módulo. En una ventana angosta, bajar hasta Stock y comprobar que el botón y el rótulo se vean juntos.
- [ ] Achicar la ventana y seleccionar un producto y una categoría. Comprobar que se pueda bajar hasta cada tabla, que se lean ambos modos de búsqueda del mostrador y que el encabezado conserve el nombre y el regreso.

## Auditoría del paquete de prueba

El 22 de diciembre de 2026, `./gradlew test --offline --rerun-tasks` aprobó 324 pruebas JUnit y 18 escenarios Cucumber con Java 21. Las pruebas SQLite cubren la reversión completa ante un fallo al guardar el historial, las vistas previas desactualizadas y la doble confirmación. Las pruebas de búsqueda conservan la diferencia entre «n» y «ñ».

Se generó un ZIP de prueba con `./build-windows.sh 2.0`. Se verificaron la integridad del ZIP, la presencia del ejecutable, el JRE y las bibliotecas de Windows para JavaFX y SQLite, y la carpeta de datos vacía. El JAR del ZIP se probó con JavaFX en Linux usando la ruta de datos de una instalación y una copia del catálogo de Marcelo. Se cotejaron los 160 productos a dos anchos, con entradas de lector simuladas, búsqueda manual, regreso al lector tras administrar y consulta del precio nuevo. Se verificaron los 14 vínculos de «categoria prueba» después del renombre. La resta de $5,50 modificó solo los dos productos elegidos con precio y agregó dos movimientos. La comprobación SQLite tras reabrir conservó los códigos, categorías, compra y stock. Los movimientos previos se conservaron con la adecuación prevista del movimiento 11. Se restauró el respaldo en una ubicación aparte y se cotejaron los 160 productos. La base original se verificó por hash antes y después.

El ensayo anterior con EvoSuite 1.2.0 fue exploratorio. El informe registró que el generador de esa versión no pudo leer el bytecode Java 21. Se generaron 188 casos sobre una compilación temporal con Java 17 y los fuentes compilaron, pero esos casos no se ejecutaron como suite. La validación de entrega usa las pruebas reproducibles de Gradle y el recorrido de JavaFX sobre una copia. Quedan las comprobaciones de Windows y el lector del local.
