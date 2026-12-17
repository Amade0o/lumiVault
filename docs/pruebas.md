# Qué debe poder hacer el negocio

Estos resultados sirven para revisar cambios con `./gradlew test`. Las pruebas automáticas usan productos inventados y bases temporales.

| Situación | Resultado esperado |
|---|---|
| El padre consulta dos códigos parecidos, uno desconocido y vuelve a consultar el primero | Cada código conocido devuelve su propio nombre y precio. El desconocido queda sin resultado. Un producto de precio cero sigue siendo identificable. |
| Busca por parte del nombre | Encuentra las coincidencias aunque escriba en mayúsculas o con espacios alrededor. |
| Marcelo ingresa un importe | Puede usar coma o punto decimal. Un negativo, un valor ambiguo o fuera de rango se rechaza antes de guardar. |
| Crea una categoría, carga un producto y cambia su precio | Al reabrir, el producto conserva código, categoría y último precio. El historial registra la edición. |
| Una escritura falla o se repite un alta | Los productos, precios y movimientos anteriores se conservan. Una salida de stock rechazada tampoco agrega historial. |
| Intenta eliminar una categoría | Si tiene productos, requiere un destino válido. JavaFX propone «Otros» cuando está disponible. La baja y el traslado se guardan juntos y conservan los códigos, precios e historial. Al cancelar o fallar, se conservan también los vínculos. |
| Reutiliza el código de un producto retirado | El historial general conserva el código original y el artículo nuevo empieza su propio historial. |
| Abre una base anterior donde falta el producto de un movimiento | La apertura conserva el movimiento con el código original. Reabrir vuelve a dar el mismo resultado. |
| Restaura un respaldo después de confirmar un precio | El catálogo restaurado contiene el último precio confirmado al hacer el respaldo, incluso con otra conexión abierta. Si falla el respaldo, el catálogo sigue disponible y hay un aviso. |

La prueba en el mostrador incluye el lector físico, el foco de la ventana, la legibilidad del precio y el acceso directo en Windows con la cuenta habitual. Los casos automatizados de consulta ejercitan la misma búsqueda que usa la pantalla.
