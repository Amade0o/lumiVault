# Instrucciones para trabajar en LumiVault

Al abrir un chat, leer los Markdown de `docs/`. Consultar [CONTEXTO.md](docs/CONTEXTO.md) para entender el uso en el mostrador y [pendiente.md](docs/pendiente.md) para conocer el orden y el estado de las tareas. Los commits los hace siempre el responsable del proyecto.

Leer siempre la [guía de diseño](docs/diseno.md) al iniciar cada chat y antes de modificar una vista. Mantenerla siempre actualizada: cuando el responsable acuerde, cambie o descarte un criterio de diseño, reflejarlo en la guía en esa misma tarea. Al cerrar un cambio visual, contrastar el resultado con la guía y revisar las demás vistas que compartan los controles afectados.

## Ramas de la versión 2

Antes de empezar cada tarea, comprobar la rama activa y los cambios pendientes con `git status --short --branch`. Si la rama activa es `main`, avisar al responsable antes de editar. `main` queda reservada para las entregas y `v2` reúne el trabajo de la versión 2.

Para cada arreglo autorizado, crear una rama desde `v2`, por ejemplo con `git switch -c fix/codigos-de-barras v2`. Si hay cambios pendientes de otra tarea, avisar antes de cambiar de rama para que el responsable pueda comitearlos en la que corresponde.

La integración se hace localmente, sin pull requests. Una vez verificado y comiteado el arreglo por el responsable, volver a `v2` con `git switch v2` e integrar allí la rama con `git merge fix/codigos-de-barras`. Los merges que creen commits también quedan a cargo del responsable. Integrar `v2` en `main` cuando el responsable apruebe la entrega de la versión completa.

## Catálogo de Marcelo al entregar la v2

Preservar intacta la copia recibida. Probar siempre sobre duplicados. Al actualizar el local, usar el catálogo vigente de Marcelo, incluidos los productos que haya cargado desde que nos dio la copia. Seguir el procedimiento de [actualización](docs/INSTRUCCIONES-WINDOWS.txt) y comprobar los códigos y precios antes de dar la entrega por terminada.

Cuando se hable de instalar la v2 en la PC de Marcelo, recordar que debe cerrar v1 y respaldar el catálogo vigente antes de copiarlo. Al abrir v2 sin un catálogo, «Abrir carpeta» lleva a `%LOCALAPPDATA%\LumiVault\data` de la cuenta del mostrador. Tras copiar los archivos de datos del respaldo, pulsar «Volver a intentar». Verificar con el ejecutable final y tomar como referencia el total de productos de ese día.

## Estilo del código

El responsable es estudiante avanzado de Computación y tiene que poder seguir el flujo y mantenerlo por su cuenta. Priorizar que la función ande bien y sea fácil de leer. Dejar los retoques estéticos para una tarea de diseño. Seguir el esquema que ya usa el proyecto para operaciones parecidas. Usar nombres que digan qué se hace y métodos breves con una tarea reconocible. Agregar clases, métodos auxiliares o validaciones cuando resuelvan un problema concreto. Probar el recorrido del usuario y qué pasa si falla una escritura.

## Cómo trabajar en cada tarea

El comercio usa este programa a diario. La prioridad de la v2 es corregir primero los fallos que afecten productos, precios, historial o recuperación de datos. Después se implementan las funcionalidades de Marcelo. Para cada arreglo crítico, reproducir el problema en una copia, comprobar el resultado al guardar y al fallar, y verificar qué pasó con los registros previos. Mantener los pedidos del cliente en la lista durante toda la estabilización.

Tomar el catálogo que Marcelo cargó con la v1 como referencia durante la planificación, implementación y verificación de cada cambio. Si el cambio afecta la lectura, escritura o presentación de datos, probarlo con una copia representativa y cotejar el resultado por código de producto. Comprobar que los precios, las categorías y el historial conserven su significado, incluidos los códigos con ceros iniciales. En una migración, identificar de antemano las diferencias esperadas y verificar que solo se produzcan las acordadas. Las ubicaciones del original y de la copia de desarrollo figuran en [CONTEXTO.md](docs/CONTEXTO.md).

1. Explicar brevemente qué se va a hacer. Empezar cuando el responsable autorice la tarea o un grupo de tareas. Una casilla pendiente indica trabajo previsto y requiere su indicación para comenzar. Durante cualquier tarea, se puede preguntar al responsable para despejar dudas. Hacer pocas preguntas, agruparlas cuando sea posible y priorizar las que puedan cambiar el alcance, el comportamiento o el resultado.
2. Limitar el cambio a la tarea acordada. Preferir soluciones sencillas que el responsable pueda entender y mantener. Cuando una llamada anidada cueste seguir, guardar primero el resultado en una variable con un nombre claro. Pasar directamente los valores que se entiendan al leer la llamada. Para pruebas que escriban datos, usar una copia de trabajo y preservar la base original de Marcelo.
3. Antes de cerrar, hacer **dos revisiones distintas del resultado final**. En ambas comprobar funcionalidad, estabilidad y seguridad, con verificaciones acordes a lo que se modificó.
   - **Primera pasada.** Recorrer el cambio frente al pedido. Verificar el flujo habitual y revisar cómo se manejan los datos, los permisos y los errores que puedan afectar ese flujo.
   - **Segunda pasada.** Contrastar el resultado con evidencia independiente de la primera lectura. Según la tarea, probar casos límite, fallos o regresiones sobre una copia. En documentación, comprobar también instrucciones, casillas y enlaces. Si hay que corregir algo, volver a verificar la versión corregida.
4. Al completar y verificar la tarea, **marcarla automáticamente con `[x]`**, sin esperar que el responsable lo pida. Registrar el avance en [pendiente.md](docs/pendiente.md), la única lista de tareas del proyecto. Marcar una tarea con subtareas cuando todas estén terminadas. Si queda algo sin resolver o verificar, conservar `[ ]` y explicar qué falta.
5. Informar qué se terminó y cómo se verificó. **Preguntar siempre antes de pasar a una tarea fuera del alcance autorizado y esperar la respuesta.** Si el responsable aprobó un grupo, se puede avanzar por sus tareas y marcar cada pendiente al terminarlo. El cierre y la actualización de las casillas forman parte de la tarea.
6. Correr los tests que correspondan para verificar el cambio.
