# Instrucciones para trabajar en LumiVault

Al abrir un chat, leer los Markdown de `docs/`. Consultar [CONTEXTO.md](docs/CONTEXTO.md) para entender el uso en el mostrador y [pendiente.md](docs/pendiente.md) para conocer el orden y el estado de las tareas. Los commits los hace siempre el responsable del proyecto.

## Cómo trabajar en cada tarea

1. Explicar brevemente qué se va a hacer. Empezar cuando el responsable autorice esa tarea. Una casilla pendiente indica trabajo previsto y requiere su indicación para comenzar.
2. Limitar el cambio a la tarea acordada. Preferir soluciones sencillas que el responsable pueda entender y mantener. Para pruebas que escriban datos, usar una copia de trabajo y preservar la base original de Marcelo.
3. Antes de cerrar, hacer **dos revisiones distintas del resultado final**. En ambas comprobar funcionalidad, estabilidad y seguridad, con verificaciones acordes a lo que se modificó.
   - **Primera pasada.** Recorrer el cambio frente al pedido. Verificar el flujo habitual y revisar cómo se manejan los datos, los permisos y los errores que puedan afectar ese flujo.
   - **Segunda pasada.** Contrastar el resultado con evidencia independiente de la primera lectura. Según la tarea, probar casos límite, fallos o regresiones sobre una copia. En documentación, comprobar también instrucciones, casillas y enlaces. Si hay que corregir algo, volver a verificar la versión corregida.
4. Al completar y verificar la tarea, **marcarla automáticamente con `[x]`**, sin esperar que el responsable lo pida. Registrar el avance en [pendiente.md](docs/pendiente.md), la única lista de tareas del proyecto. Marcar una tarea con subtareas cuando todas estén terminadas. Si queda algo sin resolver o verificar, conservar `[ ]` y explicar qué falta.
5. Informar qué se terminó y cómo se verificó. **Preguntar siempre antes de pasar a la siguiente tarea y esperar la respuesta.** El cierre y la actualización de las casillas forman parte de la tarea que acaba de terminar.
5. Cada vez que hagamos cambios quiero que revises y marques cuando terminemos un item de la lista de pendientes. Siempre que lo veas oportuno, pregunta: ¿Avanzamos al siguiente pendiente: -pendiente-?