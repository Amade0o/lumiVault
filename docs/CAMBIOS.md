# Cambios y pendientes del negocio

La [lista completa de pendientes](pendiente.md) fija el orden de trabajo. Este documento desarrolla las propuestas de diseño para conversar con Marcelo y su padre.

## Consulta de precios en el mostrador

- [ ] Abrir en una pantalla lista para escanear. Mostrar nombre y precio de venta en grande, permitir búsqueda manual por código o nombre y mantener visible el acceso «Administrar». El lector carga el código tanto para consultar un precio como para dar de alta un artículo. Al terminar una consulta, dejar el foco listo para el siguiente escaneo.
- [ ] Usar **una sola ventana**. Resolver búsquedas, formularios, errores y confirmaciones dentro de la misma pantalla. Distinguir «Código desconocido» de «Precio sin asignar». Este último corresponde a un producto existente cuyo precio está pendiente, incluido el artículo con valor cero de la copia.
- [ ] Conservar el último precio aunque el producto se agote. Registrar cuándo cambió por última vez el **precio de venta** y mostrar la fecha en el detalle de administración. Si se desconoce la fecha histórica, dejarla sin informar. Una importación o un cambio exclusivo de costo no cuentan como actualización de venta.
- [ ] Retirar las entradas, salidas, cantidades y estadísticas de valor total de inventario de la operación cotidiana. Queda pendiente rediseñar la sección de resumen según lo que ayude a consultar y mantener precios. El negocio prescinde de estados de disponibilidad, impresión y exportación de listas.

## Administración de precios

- [ ] **Corregir un precio.** Elegir el artículo de una lista con búsqueda o escanearlo y escribir su nuevo precio de venta. Admitir correcciones hacia arriba y hacia abajo.
- [ ] **Aplicar un porcentaje.** Botón «Actualizar por porcentaje». Elegir todo el catálogo, una categoría existente o productos marcados en la lista. Mostrar cantidad afectada, precio anterior y resultado antes de confirmar. Admitir también una disminución.
- [ ] **Sumar o restar pesos.** Propuesta inicial para productos seleccionados explícitamente. Así Marcelo puede marcar cinco artículos de una categoría grande sin afectar los demás.
- [ ] **Calcular y guardar.** Propuesta de redondeo al centavo más cercano al calcular el nuevo precio. Marcelo redondea al cobrar. Omitir los precios pendientes en ajustes relativos, indicar cuántos se omitieron y bloquear resultados negativos. Confirmar el lote en una sola transacción y evitar aplicarlo dos veces por doble clic.

**Idea postergada.** Dejar la automatización y las subcategorías para más adelante. Para un ajuste excepcional alcanza con seleccionar artículos en la lista. Las categorías del comercio siguen organizadas como las usa Marcelo.

- [ ] **Costo y stock anteriores.** Preparar la limpieza en una copia posterior a la validación de los datos. La base operativa actualizada debe arrancar sin costos ni cantidades heredados. El costo podrá activarse en Administración y será opcional desde ese momento. El stock queda fuera del flujo. Preservar los precios de venta, los códigos y el historial de precios. Conservar la copia original para poder consultar el historial previo, incluidas las dos entradas de stock.

## Categorías

- [ ] **Gestionar la baja de una categoría con productos.** Al eliminar una categoría, hoy los productos quedan sin categoría. La propuesta es mostrar cuántos quedarían afectados y permitir elegir un destino en la misma pantalla antes de confirmar. Reasignar y eliminar en una única operación.
- [ ] Para retirar `categoria prueba`, usar las categorías existentes y conservar cada artículo con su código original.
  - [ ] **Iluminacion.** lampara 20w fria candela
  - [ ] **Electricidad.** termica bipolar c16 stitch, termica bipolar c25 sica, toma jeluz 10a, protector de tension celeste
  - [ ] **Otros.** bateria alcalina ultra action 9v sica, pila 2023, piloa a27, 4134a fluido refrigerante, belnet aerosol, destornillador ja, destornilladores ja
  - [ ] **Confirmar con Marcelo.** «protector» iría a Electricidad si es un protector eléctrico. «forzador tangencial» iría a Otros si se vende como repuesto.
- [ ] Cotejar los códigos y precios de los 14 productos antes de retirar la categoría. Las pilas ya figuran en Otros y los dos destornilladores tienen códigos distintos. Conservar los nombres de las otras tres categorías.

## Terminación y prioridad

1. [ ] Corregir los iconos que se ven mal y verificar el icono de la aplicación, el ejecutable y los controles en Windows 10 Pro.
2. [ ] Al modificar la interfaz, separar consulta, edición de productos y actualización de precios en componentes JavaFX chicos. Hoy se concentran en `MainApp`. Mejorar lo que se toque y medir cualquier lentitud que aparezca en el uso diario antes de optimizar.
3. [ ] **Último y de prioridad muy baja:** evaluar cuánto cuesta adaptar mejor la disposición al redimensionar la ventana o cambiar la resolución. Primero comprobar la legibilidad y el flujo con el tamaño de pantalla que usan en el negocio.
