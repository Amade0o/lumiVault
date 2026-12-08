# LumiVault y el negocio de Marcelo

LumiVault es una aplicación de escritorio para un comercio chico de luminaria en Argentina. Su función principal es contestar «¿a cuánto se vende este producto?». Marcelo carga los productos y mantiene los precios. Su padre, de sesenta y pico de años, usa el programa casi todo el tiempo para atender el mostrador. Normalmente escanea el código de barras y espera ver enseguida el producto y su precio. También necesita poder buscarlo a mano.

La prioridad es conservar el catálogo y que cada consulta devuelva el precio del artículo correcto. El negocio usa Windows 10 Pro. El proyecto está hecho con Java, JavaFX y SQLite. Lo mantiene un estudiante avanzado de Computación de la UNRC. Preferimos código que pueda explicar, probar y mantener, con cambios chicos para problemas concretos.

## Para continuar en otro chat

Marcelo armó su catálogo con la versión que recibió. Su base original, en `../ULTIMA BASE DE DATOS/data/lumivault.db` desde la raíz del repositorio, es la referencia para interpretar los datos existentes. Para depurar, `./gradlew run` abre una copia persistente en `data/lumivault.db`. Esa copia puede acumular cambios de prueba. Cuando haga falta reproducir el estado exacto de la entrega de datos, usar una copia nueva en una ubicación separada. Mantener el original y los datos comerciales fuera de los commits.

La [lista de trabajo](pendiente.md) reúne los pedidos del negocio, las propuestas de diseño y las tareas técnicas, con su orden y estado.

Seguir las instrucciones de [AGENTS.md](../AGENTS.md). El próximo trabajo de código empieza cuando lo indique el responsable del proyecto. Los commits quedan a su cargo.
